package br.edu.tarefas.web;

import br.edu.tarefas.model.StatusTarefa;
import br.edu.tarefas.model.Tarefa;
import br.edu.tarefas.service.RegraNegocioException;
import br.edu.tarefas.service.TarefaNaoEncontradaException;
import br.edu.tarefas.service.TarefaService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Servidor HTTP que expõe a interface web e a API REST do sistema.
 */
public class TarefaServer implements AutoCloseable {

    private static final Pattern ROTA_ACAO =
            Pattern.compile("^/api/tarefas/(\\d+)/(prioridade|finalizar|cancelar)$");

    private final HttpServer servidor;
    private final TarefaService service;
    private final ExecutorService executor;

    public TarefaServer(int porta, TarefaService service) throws IOException {
        this.service = service;
        this.servidor = HttpServer.create(new InetSocketAddress(porta), 0);
        this.executor = Executors.newFixedThreadPool(4, tarefa -> {
            Thread thread = new Thread(tarefa, "http-tarefas");
            thread.setDaemon(true);
            return thread;
        });
        this.servidor.setExecutor(executor);
        this.servidor.createContext("/api/", this::tratarApi);
        this.servidor.createContext("/", this::tratarEstatico);
    }

    public void iniciar() {
        servidor.start();
    }

    public int porta() {
        return servidor.getAddress().getPort();
    }

    @Override
    public void close() {
        servidor.stop(0);
        executor.shutdownNow();
    }

    // ------------------------------------------------------------------ API

    private void tratarApi(HttpExchange exchange) throws IOException {
        try {
            String metodo = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
            String caminho = exchange.getRequestURI().getPath();
            Map<String, String> parametros = lerParametros(exchange);

            if (caminho.equals("/api/tarefas")) {
                if (metodo.equals("GET")) {
                    listar(exchange, parametros);
                } else if (metodo.equals("POST")) {
                    cadastrar(exchange, parametros);
                } else {
                    metodoNaoPermitido(exchange, "GET, POST");
                }
                return;
            }

            if (caminho.equals("/api/tarefas/finalizadas")) {
                if (metodo.equals("GET")) {
                    enviarJson(exchange, 200, Json.listaTarefas(service.listarFinalizadas()));
                } else {
                    metodoNaoPermitido(exchange, "GET");
                }
                return;
            }

            Matcher rota = ROTA_ACAO.matcher(caminho);
            if (rota.matches()) {
                long id = Long.parseLong(rota.group(1));
                String acao = rota.group(2);

                if (acao.equals("prioridade") && metodo.equals("PUT")) {
                    boolean prioridade = Boolean.parseBoolean(parametros.getOrDefault("prioridade", "false"));
                    enviarJson(exchange, 200, Json.tarefa(service.alterarPrioridade(id, prioridade)));
                } else if (acao.equals("finalizar") && metodo.equals("POST")) {
                    enviarJson(exchange, 200, Json.tarefa(service.finalizar(id)));
                } else if (acao.equals("cancelar") && metodo.equals("POST")) {
                    enviarJson(exchange, 200, Json.tarefa(service.cancelar(id)));
                } else {
                    metodoNaoPermitido(exchange, acao.equals("prioridade") ? "PUT" : "POST");
                }
                return;
            }

            enviarJson(exchange, 404, Json.erro("Recurso não encontrado."));
        } catch (TarefaNaoEncontradaException e) {
            enviarJson(exchange, 404, Json.erro(e.getMessage()));
        } catch (RegraNegocioException e) {
            enviarJson(exchange, 400, Json.erro(e.getMessage()));
        } catch (Exception e) {
            enviarJson(exchange, 500, Json.erro("Erro interno do servidor."));
        } finally {
            exchange.close();
        }
    }

    /** RF-05, RF-06 e RF-07: listagem e pesquisa. */
    private void listar(HttpExchange exchange, Map<String, String> parametros) throws IOException {
        String termo = parametros.get("q");
        StatusTarefa status = lerStatus(parametros.get("status"));
        Boolean prioridade = lerPrioridadeOpcional(parametros.get("prioridade"));

        List<Tarefa> tarefas = service.pesquisar(termo, status, prioridade);
        enviarJson(exchange, 200, Json.listaTarefas(tarefas));
    }

    /** RF-01 e RF-02: cadastro com prioridade opcional. */
    private void cadastrar(HttpExchange exchange, Map<String, String> parametros) throws IOException {
        String titulo = parametros.get("titulo");
        String descricao = parametros.get("descricao");
        boolean prioridade = Boolean.parseBoolean(parametros.getOrDefault("prioridade", "false"));

        Tarefa tarefa = service.criar(titulo, descricao, prioridade);
        exchange.getResponseHeaders().set("Location", "/api/tarefas/" + tarefa.getId());
        enviarJson(exchange, 201, Json.tarefa(tarefa));
    }

    private StatusTarefa lerStatus(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return StatusTarefa.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("Status inválido: " + valor);
        }
    }

    private Boolean lerPrioridadeOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        if (valor.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (valor.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        throw new RegraNegocioException("Prioridade inválida: " + valor);
    }

    private Map<String, String> lerParametros(HttpExchange exchange) throws IOException {
        Map<String, String> parametros = new HashMap<>();

        String consulta = exchange.getRequestURI().getRawQuery();
        if (consulta != null && !consulta.isBlank()) {
            decodificarFormulario(consulta, parametros);
        }

        String metodo = exchange.getRequestMethod();
        if (metodo.equalsIgnoreCase("POST") || metodo.equalsIgnoreCase("PUT")) {
            try (InputStream entrada = exchange.getRequestBody()) {
                String corpo = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
                if (!corpo.isBlank()) {
                    decodificarFormulario(corpo, parametros);
                }
            }
        }
        return parametros;
    }

    private void decodificarFormulario(String texto, Map<String, String> destino) {
        for (String par : texto.split("&")) {
            if (par.isBlank()) {
                continue;
            }
            int separador = par.indexOf('=');
            String chave = separador >= 0 ? par.substring(0, separador) : par;
            String valor = separador >= 0 ? par.substring(separador + 1) : "";
            destino.put(
                    URLDecoder.decode(chave, StandardCharsets.UTF_8),
                    URLDecoder.decode(valor, StandardCharsets.UTF_8));
        }
    }

    private void metodoNaoPermitido(HttpExchange exchange, String permitidos) throws IOException {
        exchange.getResponseHeaders().set("Allow", permitidos);
        enviarJson(exchange, 405, Json.erro("Método não permitido."));
    }

    private void enviarJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] corpo = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, corpo.length);
        try (OutputStream saida = exchange.getResponseBody()) {
            saida.write(corpo);
        }
    }

    // -------------------------------------------------------------- Estático

    private void tratarEstatico(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
                exchange.getResponseHeaders().set("Allow", "GET");
                enviarJson(exchange, 405, Json.erro("Método não permitido."));
                return;
            }

            String caminho = exchange.getRequestURI().getPath();
            if (caminho.equals("/")) {
                caminho = "/index.html";
            }
            if (caminho.equals("/favicon.ico")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }
            if (!caminho.matches("^/[A-Za-z0-9._-]+$")) {
                enviarJson(exchange, 404, Json.erro("Recurso não encontrado."));
                return;
            }

            try (InputStream recurso = TarefaServer.class.getResourceAsStream("/public" + caminho)) {
                if (recurso == null) {
                    enviarJson(exchange, 404, Json.erro("Recurso não encontrado."));
                    return;
                }
                byte[] conteudo = recurso.readAllBytes();
                exchange.getResponseHeaders().set("Content-Type", tipoConteudo(caminho));
                exchange.sendResponseHeaders(200, conteudo.length);
                try (OutputStream saida = exchange.getResponseBody()) {
                    saida.write(conteudo);
                }
            }
        } finally {
            exchange.close();
        }
    }

    private String tipoConteudo(String caminho) {
        if (caminho.endsWith(".css")) {
            return "text/css; charset=UTF-8";
        }
        if (caminho.endsWith(".js")) {
            return "application/javascript; charset=UTF-8";
        }
        return "text/html; charset=UTF-8";
    }
}
