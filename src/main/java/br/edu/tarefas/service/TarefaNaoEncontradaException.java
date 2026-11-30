package br.edu.tarefas.service;

/**
 * Lançada quando a tarefa informada não existe.
 */
public class TarefaNaoEncontradaException extends RegraNegocioException {

    public TarefaNaoEncontradaException(long id) {
        super("Tarefa #" + id + " não encontrada.");
    }
}
