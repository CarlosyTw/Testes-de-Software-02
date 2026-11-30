package br.edu.tarefas.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatusTarefaTest {

    @Test
    void deveConterValoresEsperadosNaOrdem() {
        StatusTarefa[] valores = StatusTarefa.values();

        assertArrayEquals(new StatusTarefa[]{
                StatusTarefa.PENDENTE,
                StatusTarefa.FINALIZADA,
                StatusTarefa.CANCELADA
        }, valores);
    }

    @Test
    void valueOfDeveResolverNomes() {
        assertEquals(StatusTarefa.PENDENTE, StatusTarefa.valueOf("PENDENTE"));
        assertEquals(StatusTarefa.FINALIZADA, StatusTarefa.valueOf("FINALIZADA"));
        assertEquals(StatusTarefa.CANCELADA, StatusTarefa.valueOf("CANCELADA"));
    }
}
