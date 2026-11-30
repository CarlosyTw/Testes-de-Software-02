package br.edu.tarefas.web;

import br.edu.tarefas.repository.TarefaRepository;
import br.edu.tarefas.service.TarefaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class TarefaServerTest {

    private TarefaService service;
    private TarefaServer server;
    private HttpClient client;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        service = new TarefaService(new TarefaRepository());
        server = new TarefaServer(0, service);
        server.iniciar();
        client = HttpClient.newHttpClient();
        baseUrl = "http://localhost:" + server.porta();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.close();
        }
    }

    @Test
    void deveCadastrarEListarTarefas() throws Exception {
        HttpResponse<String> cadastro = postForm("/api/tarefas",
                "titulo=Estudar&descricao=JUnit&prioridade=true");

        assertEquals(201, cadastro.statusCode());
        assertEquals("application/json; charset=UTF-8", cadastro.headers().firstValue("Content-Type").orElse(""));
        assertTrue(cadastro.headers().firstValue("Location").orElse("").startsWith("/api/tarefas/"));
        assertTrue(cadastro.body().contains("\"titulo\":\"Estudar\""));
        assertTrue(cadastro.body().contains("\"prioridade\":true"));

        HttpResponse<String> lista = get("/api/tarefas");
        assertEquals(200, lista.statusCode());
        assertTrue(lista.body().contains("\"id\":1"));
    }

    @Test
    void deveListarFinalizadasEPesquisar() throws Exception {
        postForm("/api/tarefas", "titulo=A&prioridade=false");
        postForm("/api/tarefas", "titulo=B&prioridade=false");
        post("/api/tarefas/1/finalizar", "");

        HttpResponse<String> finalizadas = get("/api/tarefas/finalizadas");
        assertEquals(200, finalizadas.statusCode());
        assertTrue(finalizadas.body().contains("\"id\":1"));
        assertFalse(finalizadas.body().contains("\"id\":2"));

        HttpResponse<String> pesquisa = get("/api/tarefas?q=B&status=PENDENTE&prioridade=false");
        assertEquals(200, pesquisa.statusCode());
        assertFalse(pesquisa.body().contains("\"id\":1"));
        assertTrue(pesquisa.body().contains("\"id\":2"));
    }

    @Test
    void deveAlterarPrioridadeFinalizarECancelar() throws Exception {
        postForm("/api/tarefas", "titulo=A&descricao=");
        postForm("/api/tarefas", "titulo=B&descricao=");
        postForm("/api/tarefas", "titulo=C&descricao=");

        HttpResponse<String> prioridade = putForm("/api/tarefas/1/prioridade", "prioridade=true");
        assertEquals(200, prioridade.statusCode());
        assertTrue(prioridade.body().contains("\"prioridade\":true"));

        HttpResponse<String> finalizar = post("/api/tarefas/2/finalizar", "");
        assertEquals(200, finalizar.statusCode());
        assertTrue(finalizar.body().contains("\"status\":\"FINALIZADA\""));
        assertTrue(finalizar.body().contains("\"finalizadaEm\":\""));

        HttpResponse<String> cancelar = post("/api/tarefas/3/cancelar", "");
        assertEquals(200, cancelar.statusCode());
        assertTrue(cancelar.body().contains("\"status\":\"CANCELADA\""));
    }

    @Test
    void deveRetornarErrosDeNegocioENaoEncontrado() throws Exception {
        HttpResponse<String> naoEncontrada = post("/api/tarefas/999/finalizar", "");
        assertEquals(404, naoEncontrada.statusCode());
        assertTrue(naoEncontrada.body().contains("Tarefa #999"));

        HttpResponse<String> invalida = postForm("/api/tarefas", "titulo=&descricao=x");
        assertEquals(400, invalida.statusCode());
        assertTrue(invalida.body().contains("título"));

        postForm("/api/tarefas", "titulo=A");
        post("/api/tarefas/1/finalizar", "");
        HttpResponse<String> regra = post("/api/tarefas/1/cancelar", "");
        assertEquals(400, regra.statusCode());
        assertTrue(regra.body().contains("finalizada"));
    }

    @Test
    void deveValidarParametrosDeFiltroEMetodos() throws Exception {
        HttpResponse<String> statusInvalido = get("/api/tarefas?status=INVALIDO");
        assertEquals(400, statusInvalido.statusCode());
        assertTrue(statusInvalido.body().contains("Status inválido"));

        HttpResponse<String> prioridadeInvalida = get("/api/tarefas?prioridade=talvez");
        assertEquals(400, prioridadeInvalida.statusCode());
        assertTrue(prioridadeInvalida.body().contains("Prioridade inválida"));

        HttpResponse<String> metodoApi = send("DELETE", "/api/tarefas", "");
        assertEquals(405, metodoApi.statusCode());
        assertEquals("GET, POST", metodoApi.headers().firstValue("Allow").orElse(""));

        HttpResponse<String> metodoFinalizadas = post("/api/tarefas/finalizadas", "");
        assertEquals(405, metodoFinalizadas.statusCode());
        assertEquals("GET", metodoFinalizadas.headers().firstValue("Allow").orElse(""));

        postForm("/api/tarefas", "titulo=A");
        HttpResponse<String> metodoAcao = get("/api/tarefas/1/finalizar");
        assertEquals(405, metodoAcao.statusCode());
        assertEquals("POST", metodoAcao.headers().firstValue("Allow").orElse(""));

        HttpResponse<String> metodoPrioridade = post("/api/tarefas/1/prioridade", "prioridade=true");
        assertEquals(405, metodoPrioridade.statusCode());
        assertEquals("PUT", metodoPrioridade.headers().firstValue("Allow").orElse(""));
    }

    @Test
    void deveRetornar404ParaRecursoApiInexistente() throws Exception {
        HttpResponse<String> resp = get("/api/nao-existe");
        assertEquals(404, resp.statusCode());
        assertTrue(resp.body().contains("Recurso não encontrado"));
    }

    @Test
    void deveServirArquivosEstaticosEValidarAcesso() throws Exception {
        HttpResponse<String> raiz = get("/");
        assertEquals(200, raiz.statusCode());
        assertTrue(raiz.headers().firstValue("Content-Type").orElse("").contains("text/html"));
        assertTrue(raiz.body().toLowerCase().contains("<html"));

        HttpResponse<String> css = get("/style.css");
        assertEquals(200, css.statusCode());
        assertTrue(css.headers().firstValue("Content-Type").orElse("").contains("text/css"));

        HttpResponse<String> js = get("/app.js");
        assertEquals(200, js.statusCode());
        assertTrue(js.headers().firstValue("Content-Type").orElse("").contains("application/javascript"));

        HttpResponse<String> favicon = get("/favicon.ico");
        assertEquals(204, favicon.statusCode());

        HttpResponse<String> inexistente = get("/nao-existe.html");
        assertEquals(404, inexistente.statusCode());

        HttpResponse<String> invalido = get("/../secreto.txt");
        assertEquals(404, invalido.statusCode());

        HttpResponse<String> metodo = post("/index.html", "");
        assertEquals(405, metodo.statusCode());
        assertEquals("GET", metodo.headers().firstValue("Allow").orElse(""));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send("GET", path, null);
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return send("POST", path, body == null ? "" : body);
    }

    private HttpResponse<String> postForm(String path, String formBody) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> putForm(String path, String formBody) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .PUT(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path));
        if ("GET".equals(method)) {
            builder.GET();
        } else {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body == null ? "" : body, StandardCharsets.UTF_8));
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
