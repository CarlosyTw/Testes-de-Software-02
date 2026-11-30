package br.edu.tarefas;

import br.edu.tarefas.repository.TarefaRepository;
import br.edu.tarefas.service.TarefaService;
import br.edu.tarefas.web.TarefaServer;

import java.io.IOException;

/**
 * Ponto de entrada da aplicação web.
 *
 * Uso: java -cp out br.edu.tarefas.App [porta]
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) throws IOException {
        int porta = 8080;
        if (args.length > 0) {
            try {
                porta = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Porta inválida: " + args[0]);
                System.exit(1);
            }
        }

        TarefaService service = new TarefaService(new TarefaRepository());
        TarefaServer servidor = new TarefaServer(porta, service);
        servidor.iniciar();
        Runtime.getRuntime().addShutdownHook(new Thread(servidor::close));

        System.out.println();
        System.out.println("  Gerenciador de Tarefas");
        System.out.println("  Acesse: http://localhost:" + servidor.porta());
        System.out.println("  Pressione Ctrl+C para encerrar.");
        System.out.println();
    }
}
