package br.edu.tarefas.service;

import br.edu.tarefas.model.StatusTarefa;
import br.edu.tarefas.model.Tarefa;
import br.edu.tarefas.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TarefaServiceTest {

    private TarefaRepository repositorio;
    private TarefaService service;

    @BeforeEach
    void setUp() {
        repositorio = new TarefaRepository();
        service = new TarefaService(repositorio);
    }

    // --- RF-01: criação ---

    @Test
    void criarDeveCadastrarTarefaValida() {
        Tarefa tarefa = service.criar("  Estudar  ", "  JUnit  ", true);

        assertEquals(1L, tarefa.getId());
        assertEquals("Estudar", tarefa.getTitulo());
        assertEquals("JUnit", tarefa.getDescricao());
        assertTrue(tarefa.isPrioridade());
        assertEquals(StatusTarefa.PENDENTE, tarefa.getStatus());
        assertNotNull(tarefa.getCriadaEm());
    }

    @Test
    void criarDeveAceitarDescricaoNulaComoVazia() {
        Tarefa tarefa = service.criar("Titulo", null, false);

        assertEquals("", tarefa.getDescricao());
    }

    @Test
    void criarDeveRejeitarTituloNulo() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.criar(null, "d", false));
        assertEquals("O título da tarefa é obrigatório.", ex.getMessage());
    }

    @Test
    void criarDeveRejeitarTituloVazioOuEspacos() {
        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.criar("   ", "d", false));
        assertEquals("O título da tarefa é obrigatório.", ex.getMessage());
    }

    @Test
    void criarDeveRejeitarTituloAcimaDoLimite() {
        String tituloLongo = "a".repeat(TarefaService.TAMANHO_MAXIMO_TITULO + 1);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.criar(tituloLongo, "d", false));
        assertTrue(ex.getMessage().contains("título"));
        assertTrue(ex.getMessage().contains(String.valueOf(TarefaService.TAMANHO_MAXIMO_TITULO)));
    }

    @Test
    void criarDeveAceitarTituloNoLimite() {
        String tituloLimite = "a".repeat(TarefaService.TAMANHO_MAXIMO_TITULO);

        Tarefa tarefa = service.criar(tituloLimite, "", false);

        assertEquals(TarefaService.TAMANHO_MAXIMO_TITULO, tarefa.getTitulo().length());
    }

    @Test
    void criarDeveRejeitarDescricaoAcimaDoLimite() {
        String descricaoLonga = "d".repeat(TarefaService.TAMANHO_MAXIMO_DESCRICAO + 1);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.criar("Titulo", descricaoLonga, false));
        assertTrue(ex.getMessage().contains("descrição"));
    }

    @Test
    void criarDeveAceitarDescricaoNoLimite() {
        String descricaoLimite = "d".repeat(TarefaService.TAMANHO_MAXIMO_DESCRICAO);

        Tarefa tarefa = service.criar("Titulo", descricaoLimite, false);

        assertEquals(TarefaService.TAMANHO_MAXIMO_DESCRICAO, tarefa.getDescricao().length());
    }

    // --- RF-02: prioridade ---

    @Test
    void alterarPrioridadeDeveAtualizarTarefaPendente() {
        Tarefa tarefa = service.criar("T", "", false);

        Tarefa atualizada = service.alterarPrioridade(tarefa.getId(), true);

        assertTrue(atualizada.isPrioridade());
        assertSame(tarefa, atualizada);
    }

    @Test
    void alterarPrioridadeDeveFalharParaTarefaFinalizada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.finalizar(tarefa.getId());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.alterarPrioridade(tarefa.getId(), true));
        assertEquals("Somente tarefas pendentes podem ter a prioridade alterada.", ex.getMessage());
    }

    @Test
    void alterarPrioridadeDeveFalharParaTarefaCancelada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.cancelar(tarefa.getId());

        assertThrows(RegraNegocioException.class,
                () -> service.alterarPrioridade(tarefa.getId(), true));
    }

    @Test
    void alterarPrioridadeDeveFalharParaIdInexistente() {
        assertThrows(TarefaNaoEncontradaException.class,
                () -> service.alterarPrioridade(999L, true));
    }

    // --- RF-03: cancelar ---

    @Test
    void cancelarDeveCancelarTarefaPendente() {
        Tarefa tarefa = service.criar("T", "", false);

        Tarefa cancelada = service.cancelar(tarefa.getId());

        assertEquals(StatusTarefa.CANCELADA, cancelada.getStatus());
    }

    @Test
    void cancelarDeveFalharParaTarefaFinalizada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.finalizar(tarefa.getId());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.cancelar(tarefa.getId()));
        assertEquals("Uma tarefa finalizada não pode ser cancelada.", ex.getMessage());
    }

    @Test
    void cancelarDeveFalharParaTarefaJaCancelada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.cancelar(tarefa.getId());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.cancelar(tarefa.getId()));
        assertEquals("A tarefa já está cancelada.", ex.getMessage());
    }

    // --- RF-04: finalizar ---

    @Test
    void finalizarDeveFinalizarTarefaPendente() {
        Tarefa tarefa = service.criar("T", "", false);

        Tarefa finalizada = service.finalizar(tarefa.getId());

        assertEquals(StatusTarefa.FINALIZADA, finalizada.getStatus());
        assertNotNull(finalizada.getFinalizadaEm());
    }

    @Test
    void finalizarDeveFalharParaTarefaJaFinalizada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.finalizar(tarefa.getId());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.finalizar(tarefa.getId()));
        assertEquals("A tarefa já está finalizada.", ex.getMessage());
    }

    @Test
    void finalizarDeveFalharParaTarefaCancelada() {
        Tarefa tarefa = service.criar("T", "", false);
        service.cancelar(tarefa.getId());

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> service.finalizar(tarefa.getId()));
        assertEquals("Uma tarefa cancelada não pode ser finalizada.", ex.getMessage());
    }

    // --- busca ---

    @Test
    void buscarDeveRetornarTarefaExistente() {
        Tarefa tarefa = service.criar("T", "", false);

        Tarefa encontrada = service.buscar(tarefa.getId());

        assertSame(tarefa, encontrada);
    }

    @Test
    void buscarDeveLancarExcecaoParaIdInexistente() {
        TarefaNaoEncontradaException ex = assertThrows(TarefaNaoEncontradaException.class,
                () -> service.buscar(42L));
        assertEquals("Tarefa #42 não encontrada.", ex.getMessage());
    }

    // --- RF-05: listagem ---

    @Test
    void listarTodasDeveOrdenarPrioritariasPrimeiroEPorId() {
        Tarefa t1 = service.criar("A", "", false);
        Tarefa t2 = service.criar("B", "", true);
        Tarefa t3 = service.criar("C", "", false);
        Tarefa t4 = service.criar("D", "", true);

        List<Tarefa> lista = service.listarTodas();

        assertEquals(List.of(t2, t4, t1, t3), lista);
    }

    @Test
    void listarTodasDeveRetornarListaVaziaQuandoNaoHaTarefas() {
        assertTrue(service.listarTodas().isEmpty());
    }

    // --- RF-06: finalizadas ---

    @Test
    void listarFinalizadasDeveRetornarApenasFinalizadas() {
        Tarefa t1 = service.criar("A", "", false);
        service.criar("B", "", false);
        Tarefa t3 = service.criar("C", "", false);
        service.finalizar(t1.getId());
        service.finalizar(t3.getId());

        List<Tarefa> finalizadas = service.listarFinalizadas();

        assertEquals(2, finalizadas.size());
        assertTrue(finalizadas.stream().allMatch(t -> t.getStatus() == StatusTarefa.FINALIZADA));
        assertTrue(finalizadas.stream().anyMatch(t -> t.getId() == t1.getId()));
        assertTrue(finalizadas.stream().anyMatch(t -> t.getId() == t3.getId()));
    }

    // --- RF-07: pesquisa ---

    @Test
    void pesquisarDeveFiltrarPorTituloDescricaoIdEStatus() {
        Tarefa t1 = service.criar("Estudar Java", "capítulo 1", false);
        service.criar("Comprar pão", "mercado", false);
        service.finalizar(t1.getId());

        assertEquals(1, service.pesquisar("java", null, null).size());
        assertEquals(1, service.pesquisar("mercado", null, null).size());
        assertEquals(1, service.pesquisar(String.valueOf(t1.getId()), null, null).size());
        assertEquals(1, service.pesquisar("finalizada", null, null).size());
    }

    @Test
    void pesquisarDeveSerCaseInsensitiveEIgnorarEspacos() {
        service.criar("Estudar TESTES", "", false);

        assertEquals(1, service.pesquisar("  testes  ", null, null).size());
    }

    @Test
    void pesquisarDeveCombinarTermoStatusEPrioridade() {
        Tarefa t1 = service.criar("Estudar", "", true);
        service.criar("Estudar mais", "", false);
        service.finalizar(t1.getId());

        List<Tarefa> resultado = service.pesquisar("estudar", StatusTarefa.FINALIZADA, true);

        assertEquals(1, resultado.size());
        assertEquals(t1.getId(), resultado.get(0).getId());
    }

    @Test
    void pesquisarComTermoVazioOuNuloDeveRetornarConformeFiltros() {
        service.criar("A", "", true);
        service.criar("B", "", false);

        assertEquals(2, service.pesquisar(null, null, null).size());
        assertEquals(2, service.pesquisar("", null, null).size());
        assertEquals(1, service.pesquisar(null, null, true).size());
    }

    @Test
    void pesquisarDeveRetornarListaVaziaQuandoNadaCorresponde() {
        service.criar("Alpha", "", false);

        assertTrue(service.pesquisar("beta", null, null).isEmpty());
    }
}
