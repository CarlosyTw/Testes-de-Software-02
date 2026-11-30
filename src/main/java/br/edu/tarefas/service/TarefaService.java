package br.edu.tarefas.service;

import br.edu.tarefas.model.StatusTarefa;
import br.edu.tarefas.model.Tarefa;
import br.edu.tarefas.repository.TarefaRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Regras de negócio do gerenciador de tarefas.
 */
public class TarefaService {

    public static final int TAMANHO_MAXIMO_TITULO = 120;
    public static final int TAMANHO_MAXIMO_DESCRICAO = 500;

    private static final Comparator<Tarefa> ORDEM_LISTAGEM =
            Comparator.comparing(Tarefa::isPrioridade).reversed()
                    .thenComparingLong(Tarefa::getId);

    private final TarefaRepository repositorio;

    public TarefaService(TarefaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** RF-01: cadastra uma nova tarefa. */
    public synchronized Tarefa criar(String titulo, String descricao, boolean prioridade) {
        String tituloLimpo = titulo == null ? "" : titulo.trim();
        if (tituloLimpo.isEmpty()) {
            throw new RegraNegocioException("O título da tarefa é obrigatório.");
        }
        if (tituloLimpo.length() > TAMANHO_MAXIMO_TITULO) {
            throw new RegraNegocioException(
                    "O título deve ter no máximo " + TAMANHO_MAXIMO_TITULO + " caracteres.");
        }

        String descricaoLimpa = descricao == null ? "" : descricao.trim();
        if (descricaoLimpa.length() > TAMANHO_MAXIMO_DESCRICAO) {
            throw new RegraNegocioException(
                    "A descrição deve ter no máximo " + TAMANHO_MAXIMO_DESCRICAO + " caracteres.");
        }

        Tarefa tarefa = new Tarefa(repositorio.proximoId(), tituloLimpo, descricaoLimpa, prioridade);
        return repositorio.salvar(tarefa);
    }

    /** RF-02: marca ou desmarca uma tarefa como prioridade. */
    public synchronized Tarefa alterarPrioridade(long id, boolean prioridade) {
        Tarefa tarefa = buscar(id);
        exigirPendente(tarefa, "ter a prioridade alterada");
        tarefa.alterarPrioridade(prioridade);
        return tarefa;
    }

    /** RF-03: cancela uma tarefa existente. */
    public synchronized Tarefa cancelar(long id) {
        Tarefa tarefa = buscar(id);
        if (tarefa.getStatus() == StatusTarefa.FINALIZADA) {
            throw new RegraNegocioException("Uma tarefa finalizada não pode ser cancelada.");
        }
        if (tarefa.getStatus() == StatusTarefa.CANCELADA) {
            throw new RegraNegocioException("A tarefa já está cancelada.");
        }
        tarefa.cancelar();
        return tarefa;
    }

    /** RF-04: finaliza uma tarefa pendente. */
    public synchronized Tarefa finalizar(long id) {
        Tarefa tarefa = buscar(id);
        if (tarefa.getStatus() == StatusTarefa.FINALIZADA) {
            throw new RegraNegocioException("A tarefa já está finalizada.");
        }
        if (tarefa.getStatus() == StatusTarefa.CANCELADA) {
            throw new RegraNegocioException("Uma tarefa cancelada não pode ser finalizada.");
        }
        tarefa.finalizar(LocalDateTime.now());
        return tarefa;
    }

    public synchronized Tarefa buscar(long id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new TarefaNaoEncontradaException(id));
    }

    /** RF-05: lista todas as tarefas, prioridades primeiro. */
    public synchronized List<Tarefa> listarTodas() {
        return repositorio.listarTodas().stream()
                .sorted(ORDEM_LISTAGEM)
                .toList();
    }

    /** RF-06: lista apenas as tarefas finalizadas. */
    public synchronized List<Tarefa> listarFinalizadas() {
        return listarTodas().stream()
                .filter(tarefa -> tarefa.getStatus() == StatusTarefa.FINALIZADA)
                .toList();
    }

    /**
     * RF-07: pesquisa tarefas por atributos.
     * O termo é comparado com título, descrição, identificador e status.
     * Os filtros de status e prioridade são opcionais.
     */
    public synchronized List<Tarefa> pesquisar(String termo, StatusTarefa status, Boolean prioridade) {
        String busca = termo == null ? "" : termo.trim().toLowerCase(Locale.ROOT);

        return listarTodas().stream()
                .filter(tarefa -> status == null || tarefa.getStatus() == status)
                .filter(tarefa -> prioridade == null || tarefa.isPrioridade() == prioridade)
                .filter(tarefa -> busca.isEmpty() || corresponde(tarefa, busca))
                .toList();
    }

    private boolean corresponde(Tarefa tarefa, String busca) {
        return tarefa.getTitulo().toLowerCase(Locale.ROOT).contains(busca)
                || tarefa.getDescricao().toLowerCase(Locale.ROOT).contains(busca)
                || String.valueOf(tarefa.getId()).equals(busca)
                || tarefa.getStatus().name().toLowerCase(Locale.ROOT).contains(busca);
    }

    private void exigirPendente(Tarefa tarefa, String acao) {
        if (tarefa.getStatus() != StatusTarefa.PENDENTE) {
            throw new RegraNegocioException(
                    "Somente tarefas pendentes podem " + acao + ".");
        }
    }
}
