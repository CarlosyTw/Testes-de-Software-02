package br.edu.tarefas.repository;

import br.edu.tarefas.model.Tarefa;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repositório em memória. Mantém as tarefas enquanto a aplicação estiver em execução.
 */
public class TarefaRepository {

    private final Map<Long, Tarefa> tarefas = new LinkedHashMap<>();
    private long proximoId = 1;

    public synchronized long proximoId() {
        return proximoId++;
    }

    public synchronized Tarefa salvar(Tarefa tarefa) {
        tarefas.put(tarefa.getId(), tarefa);
        return tarefa;
    }

    public synchronized Optional<Tarefa> buscarPorId(long id) {
        return Optional.ofNullable(tarefas.get(id));
    }

    public synchronized List<Tarefa> listarTodas() {
        return List.copyOf(tarefas.values());
    }

    public synchronized void limpar() {
        tarefas.clear();
        proximoId = 1;
    }
}
