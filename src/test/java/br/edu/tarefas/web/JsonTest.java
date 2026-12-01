package br.edu.tarefas.web;

import br.edu.tarefas.model.StatusTarefa;
import br.edu.tarefas.model.Tarefa;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonTest {

    @Test
    void escaparDeveTratarCaracteresEspeciais() {
        assertEquals("", Json.escapar(null));
        assertEquals("simples", Json.escapar("simples"));
        assertEquals("a\\\"b\\\\c", Json.escapar("a\"b\\c"));
        assertEquals("linha\\nquebra\\rretorno\\ttab", Json.escapar("linha\nquebra\rretorno\ttab"));
    }

    @Test
    void escaparDeveEscaparControleUnicode() {
        String valor = "a" + '\u0001' + "b";

        assertEquals("a\\u0001b", Json.escapar(valor));
    }

    @Test
    void tarefaDeveSerializarCamposObrigatorios() {
        LocalDateTime criada = LocalDateTime.of(2026, 11, 30, 10, 0, 0);
        Tarefa tarefa = new Tarefa(7L, "Titulo", "Desc", true, StatusTarefa.PENDENTE, criada, null);

        String json = Json.tarefa(tarefa);

        assertTrue(json.contains("\"id\":7"));
        assertTrue(json.contains("\"titulo\":\"Titulo\""));
        assertTrue(json.contains("\"descricao\":\"Desc\""));
        assertTrue(json.contains("\"prioridade\":true"));
        assertTrue(json.contains("\"status\":\"PENDENTE\""));
        assertTrue(json.contains("\"criadaEm\":\"2026-11-30T10:00\""));
        assertTrue(json.contains("\"finalizadaEm\":null"));
    }

    @Test
    void tarefaDeveSerializarFinalizadaEmQuandoPresente() {
        LocalDateTime criada = LocalDateTime.of(2026, 11, 30, 10, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 11, 30, 11, 0, 0);
        Tarefa tarefa = new Tarefa(1L, "T", "", false, StatusTarefa.FINALIZADA, criada, fim);

        String json = Json.tarefa(tarefa);

        assertTrue(json.contains("\"finalizadaEm\":\"2026-11-30T11:00\""));
    }

    @Test
    void listaTarefasDeveSerializarListaVaziaEPopulada() {
        LocalDateTime criada = LocalDateTime.of(2026, 1, 1, 0, 0);
        Tarefa t1 = new Tarefa(1L, "A", "", false, StatusTarefa.PENDENTE, criada, null);
        Tarefa t2 = new Tarefa(2L, "B", "", true, StatusTarefa.PENDENTE, criada, null);

        assertEquals("[]", Json.listaTarefas(List.of()));
        String json = Json.listaTarefas(List.of(t1, t2));
        assertTrue(json.startsWith("["));
        assertTrue(json.endsWith("]"));
        assertTrue(json.contains("\"id\":1"));
        assertTrue(json.contains("\"id\":2"));
    }

    @Test
    void erroDeveSerializarMensagem() {
        assertEquals("{\"erro\":\"falha\"}", Json.erro("falha"));
        assertEquals("{\"erro\":\"a\\\"b\"}", Json.erro("a\"b"));
    }
}
