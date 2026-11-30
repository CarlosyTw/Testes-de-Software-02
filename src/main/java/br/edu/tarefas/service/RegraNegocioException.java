package br.edu.tarefas.service;

/**
 * Lançada quando uma operação viola uma regra de negócio.
 */
public class RegraNegocioException extends RuntimeException {

    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
