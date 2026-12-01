package br.edu.tarefas.repository;

import br.edu.tarefas.model.Tarefa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TarefaRepositoryTest {

    private TarefaRepository repositorio;

    @BeforeEach
    void setUp() {
        repositorio = new TarefaRepository();
    }

    @Test
    void proximoIdDeveIncrementarSequencialmente() {
        assertEquals(1L, repositorio.proximoId());
        assertEquals(2L, repositorio.proximoId());
        assertEquals(3L, repositorio.proximoId());
    }

    @Test
    void salvarEBuscarPorIdDevemFuncionar() {
        Tarefa tarefa = new Tarefa(repositorio.proximoId(), "Tarefa", "Desc", false);

        repositorio.salvar(tarefa);

        Optional<Tarefa> encontrada = repositorio.buscarPorId(tarefa.getId());
        assertTrue(encontrada.isPresent());
        assertSame(tarefa, encontrada.get());
    }

    @Test
    void buscarPorIdInexistenteDeveRetornarVazio() {
        assertTrue(repositorio.buscarPorId(99L).isEmpty());
    }

    @Test
    void listarTodasDeveRetornarCopiaNaOrdemDeInsercao() {
        Tarefa t1 = repositorio.salvar(new Tarefa(repositorio.proximoId(), "A", "", false));
        Tarefa t2 = repositorio.salvar(new Tarefa(repositorio.proximoId(), "B", "", false));

        List<Tarefa> tarefas = repositorio.listarTodas();

        assertEquals(2, tarefas.size());
        assertSame(t1, tarefas.get(0));
        assertSame(t2, tarefas.get(1));
    }

    @Test
    void listarTodasDeveRetornarListaImutavel() {
        repositorio.salvar(new Tarefa(repositorio.proximoId(), "A", "", false));

        List<Tarefa> tarefas = repositorio.listarTodas();

        assertThrows(UnsupportedOperationException.class,
                () -> tarefas.add(new Tarefa(99L, "X", "", false)));
    }

    @Test
    void limparDeveRemoverTarefasEReiniciarIds() {
        repositorio.salvar(new Tarefa(repositorio.proximoId(), "A", "", false));
        repositorio.proximoId();

        repositorio.limpar();

        assertTrue(repositorio.listarTodas().isEmpty());
        assertEquals(1L, repositorio.proximoId());
    }
}
