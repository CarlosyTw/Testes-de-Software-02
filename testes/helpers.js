import { expect } from '@playwright/test';

export function prefixoUnico() {
  const sufixo = `${Date.now().toString(36)}${Math.floor(Math.random() * 1000)}`;
  return `T${sufixo.replace(/\d/g, digito => String.fromCharCode(97 + Number(digito)))}`;
}

export function cartao(page, titulo) {
  const item = page.locator('#lista-tarefas > li.tarefa');
  return item.filter({ has: page.locator('h3', { hasText: titulo }) });
}

export async function cadastrar(page, { titulo, descricao = '', prioridade = false }) {
  await page.locator('#titulo').fill(titulo);
  await page.locator('#descricao').fill(descricao);
  await page.locator('#prioridade').setChecked(prioridade);
  await page.locator('#form-tarefa button[type="submit"]').click();
  await expect(page.locator('#mensagem')).toHaveText('Tarefa cadastrada com sucesso.');
}

export async function finalizar(page, titulo) {
  await cartao(page, titulo).getByRole('button', { name: 'Finalizar' }).click();
  await expect(page.locator('#mensagem')).toHaveText('Tarefa finalizada com sucesso.');
}

export async function cancelar(page, titulo) {
  page.once('dialog', async dialog => {
    expect(dialog.message()).toContain(titulo);
    await dialog.accept();
  });
  await cartao(page, titulo).getByRole('button', { name: 'Cancelar' }).click();
  await expect(page.locator('#mensagem')).toHaveText('Tarefa cancelada.');
}

function aguardarListagem(page) {
  return page.waitForResponse(resposta =>
    resposta.url().includes('/api/tarefas?')
    && resposta.request().method() === 'GET'
    && resposta.status() === 200);
}

export async function selecionarAba(page, filtro) {
  const resposta = aguardarListagem(page);
  await page.locator(`[data-filtro="${filtro}"]`).click();
  await resposta;
}

export async function pesquisar(page, termo) {
  const resposta = aguardarListagem(page);
  await page.locator('#busca').fill(termo);
  await resposta;
}
