package br.edu.tarefas.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TarefaNaoEncontradaExceptionTest {

    @Test
    void deveFormatarMensagemComId() {
        TarefaNaoEncontradaException ex = new TarefaNaoEncontradaException(42L);

        assertEquals("Tarefa #42 não encontrada.", ex.getMessage());
        assertTrue(ex instanceof RegraNegocioException);
    }
}
