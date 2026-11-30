package br.edu.tarefas;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {

    @Test
    void construtorDeveSerPrivado() throws Exception {
        Constructor<App> ctor = App.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(ctor.getModifiers()));

        ctor.setAccessible(true);
        App instancia = ctor.newInstance();
        assertNotNull(instancia);
    }

    @Test
    void mainDeveIniciarServidorNaPortaInformada() throws Exception {
        int porta = portaLivre();
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captura = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captura, true, StandardCharsets.UTF_8));

        Thread thread = new Thread(() -> {
            try {
                App.main(new String[]{String.valueOf(porta)});
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        thread.setDaemon(true);

        try {
            thread.start();
            String saida = aguardarSaida(captura, "http://localhost:" + porta, 5000);
            assertTrue(saida.contains("Gerenciador de Tarefas"));
            assertTrue(saida.contains("Pressione Ctrl+C para encerrar."));

            aguardarPorta(porta, 3000);

            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> resp = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/tarefas")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, resp.statusCode());
            assertEquals("[]", resp.body());
        } finally {
            System.setOut(originalOut);
        }
    }

    private static int portaLivre() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static String aguardarSaida(ByteArrayOutputStream captura, String trecho, long timeoutMs) throws Exception {
        long limite = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < limite) {
            String texto = captura.toString(StandardCharsets.UTF_8);
            if (texto.contains(trecho)) {
                return texto;
            }
            Thread.sleep(50);
        }
        return captura.toString(StandardCharsets.UTF_8);
    }

    private static void aguardarPorta(int porta, long timeoutMs) throws Exception {
        long limite = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < limite) {
            try (var socket = new java.net.Socket("localhost", porta)) {
                return;
            } catch (Exception ignored) {
                Thread.sleep(50);
            }
        }
        fail("Servidor não iniciou na porta " + porta);
    }
}
