package br.edu.tarefas.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Representa uma tarefa cadastrada no sistema.
 */
public class Tarefa {

    private final long id;
    private final String titulo;
    private final String descricao;
    private boolean prioridade;
    private StatusTarefa status;
    private final LocalDateTime criadaEm;
    private LocalDateTime finalizadaEm;

    public Tarefa(long id, String titulo, String descricao, boolean prioridade) {
        this(id, titulo, descricao, prioridade, StatusTarefa.PENDENTE, LocalDateTime.now(), null);
    }

    public Tarefa(long id, String titulo, String descricao, boolean prioridade,
                  StatusTarefa status, LocalDateTime criadaEm, LocalDateTime finalizadaEm) {
        this.id = id;
        this.titulo = Objects.requireNonNull(titulo, "titulo");
        this.descricao = descricao == null ? "" : descricao;
        this.prioridade = prioridade;
        this.status = Objects.requireNonNull(status, "status");
        this.criadaEm = Objects.requireNonNull(criadaEm, "criadaEm");
        this.finalizadaEm = finalizadaEm;
    }

    public long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isPrioridade() {
        return prioridade;
    }

    public StatusTarefa getStatus() {
        return status;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public LocalDateTime getFinalizadaEm() {
        return finalizadaEm;
    }

    public void alterarPrioridade(boolean prioridade) {
        this.prioridade = prioridade;
    }

    public void finalizar(LocalDateTime momento) {
        this.status = StatusTarefa.FINALIZADA;
        this.finalizadaEm = Objects.requireNonNull(momento, "momento");
    }

    public void cancelar() {
        this.status = StatusTarefa.CANCELADA;
    }
}
