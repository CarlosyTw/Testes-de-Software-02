package br.edu.tarefas.web;

import br.edu.tarefas.model.Tarefa;

import java.util.List;

/**
 * Serialização JSON mínima, suficiente para a API do trabalho.
 */
public final class Json {

    private Json() {
    }

    public static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        StringBuilder saida = new StringBuilder(valor.length() + 16);
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            switch (c) {
                case '"' -> saida.append("\\\"");
                case '\\' -> saida.append("\\\\");
                case '\n' -> saida.append("\\n");
                case '\r' -> saida.append("\\r");
                case '\t' -> saida.append("\\t");
                default -> {
                    if (c < 0x20) {
                        saida.append(String.format("\\u%04x", (int) c));
                    } else {
                        saida.append(c);
                    }
                }
            }
        }
        return saida.toString();
    }

    public static String tarefa(Tarefa tarefa) {
        return "{"
                + "\"id\":" + tarefa.getId() + ","
                + "\"titulo\":\"" + escapar(tarefa.getTitulo()) + "\","
                + "\"descricao\":\"" + escapar(tarefa.getDescricao()) + "\","
                + "\"prioridade\":" + tarefa.isPrioridade() + ","
                + "\"status\":\"" + tarefa.getStatus().name() + "\","
                + "\"criadaEm\":\"" + tarefa.getCriadaEm() + "\","
                + "\"finalizadaEm\":" + (tarefa.getFinalizadaEm() == null
                        ? "null"
                        : "\"" + tarefa.getFinalizadaEm() + "\"")
                + "}";
    }

    public static String listaTarefas(List<Tarefa> tarefas) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < tarefas.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(tarefa(tarefas.get(i)));
        }
        return json.append(']').toString();
    }

    public static String erro(String mensagem) {
        return "{\"erro\":\"" + escapar(mensagem) + "\"}";
    }
}
