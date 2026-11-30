const estado = {
    filtro: "PENDENTE",
    busca: "",
    prioridade: ""
};

const form = document.getElementById("form-tarefa");
const campoTitulo = document.getElementById("titulo");
const campoDescricao = document.getElementById("descricao");
const campoPrioridade = document.getElementById("prioridade");
const mensagem = document.getElementById("mensagem");
const lista = document.getElementById("lista-tarefas");
const vazio = document.getElementById("vazio");
const contador = document.getElementById("contador");
const campoBusca = document.getElementById("busca");
const filtroPrioridade = document.getElementById("filtro-prioridade");
const abas = document.getElementById("abas");

let temporizadorMensagem;
let temporizadorBusca;

function mostrarMensagem(texto, erro = false) {
    mensagem.textContent = texto;
    mensagem.classList.toggle("erro", erro);
    mensagem.hidden = false;
    clearTimeout(temporizadorMensagem);
    temporizadorMensagem = setTimeout(() => {
        mensagem.hidden = true;
    }, 4000);
}

function rotuloStatus(status) {
    return { PENDENTE: "Pendente", FINALIZADA: "Finalizada", CANCELADA: "Cancelada" }[status] || status;
}

function formatarData(valor) {
    if (!valor) {
        return "";
    }
    const data = new Date(valor);
    return Number.isNaN(data.getTime())
        ? valor
        : data.toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
}

function etiqueta(texto, classe) {
    const elemento = document.createElement("span");
    elemento.className = "etiqueta " + classe;
    elemento.textContent = texto;
    return elemento;
}

function botao(texto, classe, aoClicar) {
    const elemento = document.createElement("button");
    elemento.type = "button";
    elemento.className = classe;
    elemento.textContent = texto;
    elemento.addEventListener("click", aoClicar);
    return elemento;
}

function criarCartao(tarefa) {
    const item = document.createElement("li");
    item.className = "tarefa";
    if (tarefa.prioridade) {
        item.classList.add("prioritaria");
    }
    if (tarefa.status !== "PENDENTE") {
        item.classList.add("encerrada");
    }

    const cabecalho = document.createElement("div");
    cabecalho.className = "tarefa-cabecalho";

    const titulo = document.createElement("h3");
    titulo.textContent = tarefa.titulo;
    cabecalho.appendChild(titulo);

    const etiquetas = document.createElement("div");
    etiquetas.className = "etiquetas";
    if (tarefa.prioridade) {
        etiquetas.appendChild(etiqueta("Prioridade", "prioridade"));
    }
    etiquetas.appendChild(etiqueta(rotuloStatus(tarefa.status), tarefa.status.toLowerCase()));
    cabecalho.appendChild(etiquetas);
    item.appendChild(cabecalho);

    if (tarefa.descricao) {
        const descricao = document.createElement("p");
        descricao.className = "descricao";
        descricao.textContent = tarefa.descricao;
        item.appendChild(descricao);
    }

    const meta = document.createElement("p");
    meta.className = "meta";
    meta.textContent = "#" + tarefa.id + " · Criada em " + formatarData(tarefa.criadaEm)
        + (tarefa.finalizadaEm ? " · Finalizada em " + formatarData(tarefa.finalizadaEm) : "");
    item.appendChild(meta);

    if (tarefa.status === "PENDENTE") {
        const acoes = document.createElement("div");
        acoes.className = "acoes";
        acoes.appendChild(botao(
            tarefa.prioridade ? "Remover prioridade" : "Priorizar",
            "secundario",
            () => alterarPrioridade(tarefa)));
        acoes.appendChild(botao("Finalizar", "sucesso", () => {
            executarAcao(tarefa.id, "finalizar", "Tarefa finalizada com sucesso.");
        }));
        acoes.appendChild(botao("Cancelar", "perigo", () => {
            if (confirm("Deseja realmente cancelar a tarefa \"" + tarefa.titulo + "\"?")) {
                executarAcao(tarefa.id, "cancelar", "Tarefa cancelada.");
            }
        }));
        item.appendChild(acoes);
    }

    return item;
}

function renderizar(tarefas) {
    lista.innerHTML = "";
    contador.textContent = tarefas.length === 1
        ? "1 tarefa encontrada"
        : tarefas.length + " tarefas encontradas";
    vazio.hidden = tarefas.length > 0;
    tarefas.forEach(tarefa => lista.appendChild(criarCartao(tarefa)));
}

async function carregarTarefas() {
    const parametros = new URLSearchParams();
    if (estado.filtro !== "TODAS") {
        parametros.set("status", estado.filtro);
    }
    if (estado.busca) {
        parametros.set("q", estado.busca);
    }
    if (estado.prioridade) {
        parametros.set("prioridade", estado.prioridade);
    }

    try {
        const resposta = await fetch("/api/tarefas?" + parametros.toString());
        if (!resposta.ok) {
            const corpo = await resposta.json().catch(() => ({}));
            mostrarMensagem(corpo.erro || "Não foi possível carregar as tarefas.", true);
            return;
        }
        renderizar(await resposta.json());
    } catch (erro) {
        mostrarMensagem("Falha de comunicação com o servidor.", true);
    }
}

async function requisicao(caminho, metodo, dados, mensagemSucesso) {
    try {
        const resposta = await fetch(caminho, { method: metodo, body: dados });
        const corpo = await resposta.json().catch(() => ({}));
        if (!resposta.ok) {
            mostrarMensagem(corpo.erro || "Não foi possível concluir a operação.", true);
            return;
        }
        mostrarMensagem(mensagemSucesso);
        await carregarTarefas();
    } catch (erro) {
        mostrarMensagem("Falha de comunicação com o servidor.", true);
    }
}

function alterarPrioridade(tarefa) {
    const dados = new URLSearchParams({ prioridade: String(!tarefa.prioridade) });
    const mensagemSucesso = tarefa.prioridade
        ? "Prioridade removida."
        : "Tarefa marcada como prioridade.";
    return requisicao("/api/tarefas/" + tarefa.id + "/prioridade", "PUT", dados, mensagemSucesso);
}

function executarAcao(id, acao, mensagemSucesso) {
    return requisicao("/api/tarefas/" + id + "/" + acao, "POST", new URLSearchParams(), mensagemSucesso);
}

function atualizarAbas() {
    abas.querySelectorAll("button[data-filtro]").forEach(botaoAba => {
        botaoAba.classList.toggle("ativa", botaoAba.dataset.filtro === estado.filtro);
    });
}

form.addEventListener("submit", async evento => {
    evento.preventDefault();

    const dados = new URLSearchParams();
    dados.set("titulo", campoTitulo.value);
    dados.set("descricao", campoDescricao.value);
    dados.set("prioridade", String(campoPrioridade.checked));

    try {
        const resposta = await fetch("/api/tarefas", { method: "POST", body: dados });
        const corpo = await resposta.json().catch(() => ({}));
        if (!resposta.ok) {
            mostrarMensagem(corpo.erro || "Não foi possível cadastrar a tarefa.", true);
            return;
        }
        form.reset();
        campoTitulo.focus();
        estado.filtro = "PENDENTE";
        atualizarAbas();
        mostrarMensagem("Tarefa cadastrada com sucesso.");
        await carregarTarefas();
    } catch (erro) {
        mostrarMensagem("Falha de comunicação com o servidor.", true);
    }
});

abas.addEventListener("click", evento => {
    const botaoAba = evento.target.closest("button[data-filtro]");
    if (!botaoAba) {
        return;
    }
    estado.filtro = botaoAba.dataset.filtro;
    atualizarAbas();
    carregarTarefas();
});

campoBusca.addEventListener("input", () => {
    clearTimeout(temporizadorBusca);
    temporizadorBusca = setTimeout(() => {
        estado.busca = campoBusca.value.trim();
        carregarTarefas();
    }, 250);
});

filtroPrioridade.addEventListener("change", () => {
    estado.prioridade = filtroPrioridade.value;
    carregarTarefas();
});

document.getElementById("limpar").addEventListener("click", () => {
    campoBusca.value = "";
    filtroPrioridade.value = "";
    estado.busca = "";
    estado.prioridade = "";
    carregarTarefas();
});

carregarTarefas();
