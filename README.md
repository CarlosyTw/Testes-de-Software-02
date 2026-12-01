# Gerenciador de Tarefas

## Participantes

- Carlos Henrique Dantas Melo
- Carlos Victor Anselmo Reis
- Francisco Vitor Ferreira de Araújo
- Nycollas Vinicius Rodrigues Grangeiro

Trabalho prático de **Testes de Software**: aplicação web em Java para gerenciar tarefas,
com interface web e API HTTP.

A aplicação não usa frameworks web: o servidor HTTP é o `com.sun.net.httpserver.HttpServer`
do próprio JDK. O frontend é HTML, CSS e JavaScript puro. Os dados ficam em memória
enquanto o servidor estiver em execução.

## Requisitos funcionais

| RF | Funcionalidade | Como o usuário acessa |
|----|----------------|-----------------------|
| RF-01 | Cadastro de nova tarefa | Formulário **Nova tarefa** |
| RF-02 | Assinalar tarefa como prioridade | Checkbox no cadastro e botão **Priorizar / Remover prioridade** |
| RF-03 | Cancelar tarefa existente | Botão **Cancelar** no cartão da tarefa |
| RF-04 | Finalizar tarefa | Botão **Finalizar** no cartão da tarefa |
| RF-05 | Listar tarefas existentes | Abas **Pendentes** e **Todas** |
| RF-06 | Listar tarefas finalizadas | Aba **Finalizadas** |
| RF-07 | Pesquisar por atributos | Campo de pesquisa e filtro de prioridade |

Todos os requisitos podem ser usados pela interface web, sem precisar chamar a API diretamente.

## Tecnologias

- **Java 21** (compilado com `javac`; nenhuma dependência em tempo de execução)
- **HTML + CSS + JavaScript** puro no frontend
- Armazenamento em memória (`TarefaRepository`)
- **JUnit 5** disponível em `lib/` para a etapa de testes

## Como executar

Pré-requisito: JDK 21 instalado e `java`/`javac` no `PATH`.

No Windows, dê um duplo clique em `executar.bat` ou execute:

```powershell
.\run.ps1
```

Depois acesse **http://localhost:8080**.

Para usar outra porta:

```powershell
.\run.ps1 -Porta 9090
```

O script compila a aplicação e inicia o servidor. Encerre com `Ctrl+C`.

## Testes

Os testes automatizados estao em `src/test/java` e sao executados por
`compilar.bat` (ou `.\build.ps1`) com JUnit 5:

```powershell
.\compilar.bat
```

A suíte inclui testes unitários de modelo, repositório, serviço, exceções e
serialização JSON, além de testes de integração que sobem o `TarefaServer`
de verdade e fazem requisições HTTP reais contra a API (`/api/tarefas` e
rotas de ação).

Se o jar do JUnit não estiver em `lib/`, o script baixa automaticamente do Maven Central
na primeira execução com testes.

## Estrutura do projeto

```
src/main/java/br/edu/tarefas/
  App.java                      ponto de entrada (porta 8080 por padrão)
  model/Tarefa.java             entidade tarefa
  model/StatusTarefa.java       PENDENTE, FINALIZADA, CANCELADA
  repository/TarefaRepository.java   armazenamento em memória
  service/TarefaService.java    regras de negócio
  web/TarefaServer.java         servidor HTTP, rotas da API e arquivos estáticos
  web/Json.java                 serialização JSON mínima

src/main/resources/public/      interface web (index.html, style.css, app.js)

src/test/java/                  testes automatizados (a serem adicionados pela equipe)

lib/                            JUnit 5 (usado apenas na execução dos testes)
```

## API HTTP

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/tarefas` | Lista/pesquisa tarefas. Parâmetros opcionais: `q`, `status`, `prioridade` |
| GET | `/api/tarefas/finalizadas` | Lista somente tarefas finalizadas |
| POST | `/api/tarefas` | Cadastra tarefa (`titulo`, `descricao`, `prioridade`) |
| PUT | `/api/tarefas/{id}/prioridade` | Altera a prioridade (`prioridade=true/false`) |
| POST | `/api/tarefas/{id}/finalizar` | Finaliza a tarefa |
| POST | `/api/tarefas/{id}/cancelar` | Cancela a tarefa |

Os dados são enviados como `application/x-www-form-urlencoded`. As respostas são JSON.
Códigos usados: `200` (sucesso), `201` (criação), `400` (regra de negócio), `404` (tarefa/rota
inexistente) e `405` (método não permitido).

Exemplos:

```powershell
# cadastrar
Invoke-RestMethod -Method Post http://localhost:8080/api/tarefas `
  -Body @{ titulo = "Estudar testes"; descricao = "Capítulo 1"; prioridade = "true" }

# finalizar
Invoke-RestMethod -Method Post http://localhost:8080/api/tarefas/1/finalizar

# pesquisar
Invoke-RestMethod "http://localhost:8080/api/tarefas?q=estudar&status=PENDENTE"
```

## Regras de negócio

- O título é obrigatório, tem no máximo 120 caracteres e é gravado sem espaços nas pontas.
- A descrição é opcional, tem no máximo 500 caracteres.
- Só tarefas **pendentes** podem ser priorizadas, finalizadas ou canceladas.
- Tarefas finalizadas não podem ser canceladas; tarefas canceladas não podem ser finalizadas.
- A listagem geral mostra prioritárias primeiro e, dentro de cada grupo, por ordem de cadastro.
- A pesquisa compara o termo com título, descrição, identificador e status, sem diferenciar
  maiúsculas de minúsculas, e pode ser combinada com os filtros de status e prioridade.
