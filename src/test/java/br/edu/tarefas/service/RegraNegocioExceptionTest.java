package br.edu.tarefas.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegraNegocioExceptionTest {

    @Test
    void devePreservarMensagem() {
        RegraNegocioException ex = new RegraNegocioException("mensagem");

        assertEquals("mensagem", ex.getMessage());
        assertTrue(ex instanceof RuntimeException);
    }
}
