package br.edu.tarefas.web;

import br.edu.tarefas.repository.TarefaRepository;
import br.edu.tarefas.service.TarefaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de integracao: exercem o TarefaServer de ponta a ponta, fazendo
 * requisicoes HTTP reais contra a API exposta pelo servidor embutido.
 */
class TarefaServerIntegrationTest {

    private static final Pattern ID_JSON = Pattern.compile("\"id\":(\\d+)");

    private TarefaServer servidor;
    private int porta;
    private HttpClient client;

    @BeforeEach
    void iniciarServidor() throws IOException {
        TarefaService service = new TarefaService(new TarefaRepository());
        servidor = new TarefaServer(0, service);
        servidor.iniciar();
        porta = servidor.porta();
        client = HttpClient.newHttpClient();
    }

    @AfterEach
    void pararServidor() {
        servidor.close();
    }

    private String url(String caminho) {
        return "http://localhost:" + porta + caminho;
    }

    private HttpResponse<String> get(String caminho)
            throws IOException, InterruptedException {
        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(url(caminho)))
                .GET()
                .build();
        return client.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String caminho, Map<String, String> parametros)
            throws IOException, InterruptedException {
        String corpo = form(parametros);
        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(url(caminho)))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8))
                .build();
        return client.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> put(String caminho, Map<String, String> parametros)
            throws IOException, InterruptedException {
        String corpo = form(parametros);
        HttpRequest requisicao = HttpRequest.newBuilder()
                .uri(URI.create(url(caminho)))
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .method("PUT", HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8))
                .build();
        return client.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String form(Map<String, String> parametros) {
        StringBuilder saida = new StringBuilder();
        boolean primeiro = true;
        for (Map.Entry<String, String> entrada : parametros.entrySet()) {
            if (!primeiro) {
                saida.append('&');
            }
            primeiro = false;
            saida.append(encode(entrada.getKey())).append('=').append(encode(entrada.getValue()));
        }
        return saida.toString();
    }

    private String encode(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private Map<String, String> form(String titulo, String descricao, String prioridade) {
        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("titulo", titulo);
        parametros.put("descricao", descricao);
        if (prioridade != null) {
            parametros.put("prioridade", prioridade);
        }
        return parametros;
    }

    private long extrairId(String json) {
        Matcher matcher = ID_JSON.matcher(json);
        assertTrue(matcher.find(), "JSON nao contem id: " + json);
        return Long.parseLong(matcher.group(1));
    }

    // --- RF-01: cadastro ---

    @Test
    void cadastrarDeveRetornar201ELocalizacaoDaTarefa() throws Exception {
        HttpResponse<String> resposta = post("/api/tarefas", form("Estudar Java", "capitulo 1", "true"));

        assertEquals(201, resposta.statusCode());
        assertEquals("application/json; charset=UTF-8",
                resposta.headers().firstValue("Content-Type").orElse(null));
        assertEquals("/api/tarefas/1", resposta.headers().firstValue("Location").orElse(null));

        String corpo = resposta.body();
        assertTrue(corpo.contains("\"id\":1"));
        assertTrue(corpo.contains("\"titulo\":\"Estudar Java\""));
        assertTrue(corpo.contains("\"descricao\":\"capitulo 1\""));
        assertTrue(corpo.contains("\"prioridade\":true"));
        assertTrue(corpo.contains("\"status\":\"PENDENTE\""));
    }

    @Test
    void cadastrarSemTituloDeveRetornar400() throws Exception {
        HttpResponse<String> resposta = post("/api/tarefas", form("", "descricao", "false"));

        assertEquals(400, resposta.statusCode());
        assertTrue(resposta.body().contains("O título da tarefa é obrigatório."));
    }

    @Test
    void cadastrarTituloNuloDeveRetornar400() throws Exception {
        Map<String, String> parametros = new LinkedHashMap<>();
        parametros.put("descricao", "descricao");
        HttpResponse<String> resposta = post("/api/tarefas", parametros);

        assertEquals(400, resposta.statusCode());
        assertTrue(resposta.body().contains("O título da tarefa é obrigatório."));
    }

    // --- RF-05: listagem ---

    @Test
    void listarTarefasDeveRetornarCriadas() throws Exception {
        post("/api/tarefas", form("A", "", "false"));
        post("/api/tarefas", form("B", "", "true"));

        HttpResponse<String> resposta = get("/api/tarefas");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"id\":1"));
        assertTrue(resposta.body().contains("\"id\":2"));
        // prioritarias primeiro: id 2 antes de id 1
        assertTrue(resposta.body().indexOf("\"id\":2") < resposta.body().indexOf("\"id\":1"));
    }

    @Test
    void listarTarefasVaziaDeveRetornarListaVazia() throws Exception {
        HttpResponse<String> resposta = get("/api/tarefas");

        assertEquals(200, resposta.statusCode());
        assertEquals("[]", resposta.body());
    }

    // --- RF-06: finalizadas ---

    @Test
    void listarFinalizadasDeveRetornarApenasFinalizadas() throws Exception {
        long id1 = extrairId(post("/api/tarefas", form("A", "", "false")).body());
        long id2 = extrairId(post("/api/tarefas", form("B", "", "false")).body());

        post("/api/tarefas/" + id1 + "/finalizar", Map.of());

        HttpResponse<String> resposta = get("/api/tarefas/finalizadas");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"id\":" + id1));
        assertFalse(resposta.body().contains("\"id\":" + id2));
    }

    // --- RF-02: prioridade ---

    @Test
    void alterarPrioridadeDeveAtualizarTarefa() throws Exception {
        long id = extrairId(post("/api/tarefas", form("A", "", "false")).body());

        HttpResponse<String> resposta = put("/api/tarefas/" + id + "/prioridade",
                Map.of("prioridade", "true"));

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"prioridade\":true"));
    }

    @Test
    void alterarPrioridadeValorNaoBooleanoETratadoComoFalso() throws Exception {
        long id = extrairId(post("/api/tarefas", form("A", "", "false")).body());

        // Boolean.parseBoolean e leniente: "talvez" vira false, nao rejeita
        HttpResponse<String> resposta = put("/api/tarefas/" + id + "/prioridade",
                Map.of("prioridade", "talvez"));

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"prioridade\":false"));
    }

    // --- RF-03: cancelar ---

    @Test
    void cancelarDeveAlterarStatusParaCancelada() throws Exception {
        long id = extrairId(post("/api/tarefas", form("A", "", "false")).body());

        HttpResponse<String> resposta = post("/api/tarefas/" + id + "/cancelar", Map.of());

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"status\":\"CANCELADA\""));
    }

    @Test
    void cancelarTarefaFinalizadaDeveRetornar400() throws Exception {
        long id = extrairId(post("/api/tarefas", form("A", "", "false")).body());
        post("/api/tarefas/" + id + "/finalizar", Map.of());

        HttpResponse<String> resposta = post("/api/tarefas/" + id + "/cancelar", Map.of());

        assertEquals(400, resposta.statusCode());
        assertTrue(resposta.body().contains("Uma tarefa finalizada não pode ser cancelada."));
    }

    @Test
    void cancelarTarefaInexistenteDeveRetornar404() throws Exception {
        HttpResponse<String> resposta = post("/api/tarefas/999/cancelar", Map.of());

        assertEquals(404, resposta.statusCode());
    }

    // --- RF-04: finalizar ---

    @Test
    void finalizarDeveAlterarStatusParaFinalizada() throws Exception {
        long id = extrairId(post("/api/tarefas", form("A", "", "false")).body());

        HttpResponse<String> resposta = post("/api/tarefas/" + id + "/finalizar", Map.of());

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"status\":\"FINALIZADA\""));
        assertTrue(resposta.body().contains("\"finalizadaEm\":\""));
    }

    // --- RF-07: pesquisa ---

    @Test
    void pesquisarDeveFiltrarPorTermoStatusEPrioridade() throws Exception {
        long id1 = extrairId(post("/api/tarefas", form("Estudar Java", "capitulo 1", "true")).body());
        long id2 = extrairId(post("/api/tarefas", form("Comprar pao", "mercado", "false")).body());
        post("/api/tarefas/" + id1 + "/finalizar", Map.of());

        // termo que combina com uma tarefa pendente
        HttpResponse<String> resposta = get("/api/tarefas?q=pao&status=PENDENTE");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.body().contains("\"id\":" + id2));
        assertFalse(resposta.body().contains("\"id\":" + id1));

        // termo sem correspondencia entre pendentes retorna vazio
        assertEquals("[]", get("/api/tarefas?q=java&status=PENDENTE").body());
    }

    // --- rotas e metodos nao permitidos ---

    @Test
    void rotaInexistenteDeveRetornar404() throws Exception {
        HttpResponse<String> resposta = get("/api/outra-coisa");

        assertEquals(404, resposta.statusCode());
    }

    @Test
    void metodoNaoPermitidoDeveRetornar405() throws Exception {
        // rota casa, mas GET nao e permitido para finalizar
        HttpResponse<String> resposta = get("/api/tarefas/1/finalizar");

        assertEquals(405, resposta.statusCode());
    }

    // --- arquivos estaticos ---

    @Test
    void raizDeveRetornarInterfaceWeb() throws Exception {
        HttpResponse<String> resposta = get("/");

        assertEquals(200, resposta.statusCode());
        assertTrue(resposta.headers().firstValue("Content-Type").orElse("").startsWith("text/html"));
        assertTrue(resposta.body().contains("<html"));
    }
}
