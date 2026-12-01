package br.edu.tarefas.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TarefaTest {

    @Test
    void construtorSimplesDeveIniciarPendenteSemFinalizacao() {
        Tarefa tarefa = new Tarefa(1L, "Estudar", "JUnit", true);

        assertEquals(1L, tarefa.getId());
        assertEquals("Estudar", tarefa.getTitulo());
        assertEquals("JUnit", tarefa.getDescricao());
        assertTrue(tarefa.isPrioridade());
        assertEquals(StatusTarefa.PENDENTE, tarefa.getStatus());
        assertNotNull(tarefa.getCriadaEm());
        assertNull(tarefa.getFinalizadaEm());
    }

    @Test
    void construtorSimplesDeveTratarDescricaoNulaComoVazia() {
        Tarefa tarefa = new Tarefa(2L, "Título", null, false);

        assertEquals("", tarefa.getDescricao());
    }

    @Test
    void construtorCompletoDevePreservarValores() {
        LocalDateTime criada = LocalDateTime.of(2026, 1, 10, 9, 0);
        LocalDateTime finalizada = LocalDateTime.of(2026, 1, 11, 10, 0);

        Tarefa tarefa = new Tarefa(3L, "T", "D", false, StatusTarefa.FINALIZADA, criada, finalizada);

        assertEquals(StatusTarefa.FINALIZADA, tarefa.getStatus());
        assertEquals(criada, tarefa.getCriadaEm());
        assertEquals(finalizada, tarefa.getFinalizadaEm());
    }

    @Test
    void construtorDeveRejeitarTituloNulo() {
        assertThrows(NullPointerException.class,
                () -> new Tarefa(1L, null, "desc", false));
    }

    @Test
    void construtorCompletoDeveRejeitarStatusNulo() {
        LocalDateTime agora = LocalDateTime.now();
        assertThrows(NullPointerException.class,
                () -> new Tarefa(1L, "T", "D", false, null, agora, null));
    }

    @Test
    void construtorCompletoDeveRejeitarCriadaEmNulo() {
        assertThrows(NullPointerException.class,
                () -> new Tarefa(1L, "T", "D", false, StatusTarefa.PENDENTE, null, null));
    }

    @Test
    void alterarPrioridadeDeveAtualizarValor() {
        Tarefa tarefa = new Tarefa(1L, "T", "D", false);

        tarefa.alterarPrioridade(true);
        assertTrue(tarefa.isPrioridade());

        tarefa.alterarPrioridade(false);
        assertFalse(tarefa.isPrioridade());
    }

    @Test
    void finalizarDeveAtualizarStatusEData() {
        Tarefa tarefa = new Tarefa(1L, "T", "D", false);
        LocalDateTime momento = LocalDateTime.of(2026, 5, 1, 12, 30);

        tarefa.finalizar(momento);

        assertEquals(StatusTarefa.FINALIZADA, tarefa.getStatus());
        assertEquals(momento, tarefa.getFinalizadaEm());
    }

    @Test
    void finalizarDeveRejeitarMomentoNulo() {
        Tarefa tarefa = new Tarefa(1L, "T", "D", false);

        assertThrows(NullPointerException.class, () -> tarefa.finalizar(null));
    }

    @Test
    void cancelarDeveAtualizarStatus() {
        Tarefa tarefa = new Tarefa(1L, "T", "D", false);

        tarefa.cancelar();

        assertEquals(StatusTarefa.CANCELADA, tarefa.getStatus());
        assertNull(tarefa.getFinalizadaEm());
    }
}
