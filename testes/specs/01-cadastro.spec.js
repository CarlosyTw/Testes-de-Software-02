import { test, expect } from '@playwright/test';
import { cadastrar, cartao, prefixoUnico } from '../helpers.js';

test('RF-01 e RF-02: cadastrar tarefa com descrição e prioridade pelo formulário', async ({ page }) => {
  const prefixo = prefixoUnico();
  const titulo = `${prefixo} - Estudar para a prova`;
  const descricao = `Detalhes da tarefa ${prefixo}`;

  await page.goto('/');
  await cadastrar(page, { titulo, descricao, prioridade: true });

  const item = cartao(page, titulo);
  await expect(item).toHaveCount(1);
  await expect(item.locator('h3')).toHaveText(titulo);
  await expect(item.locator('.descricao')).toHaveText(descricao);
  await expect(item.locator('.etiqueta.prioridade')).toHaveText('Prioridade');
  await expect(item.locator('.etiqueta.pendente')).toHaveText('Pendente');
  await expect(item).toHaveClass(/prioritaria/);
  await expect(item).not.toHaveClass(/encerrada/);
  await expect(item.locator('.meta')).toContainText(/#\d+ · Criada em/);

  await expect(page.locator('#titulo')).toHaveValue('');
  await expect(page.locator('#descricao')).toHaveValue('');
  await expect(page.locator('#prioridade')).not.toBeChecked();
  await expect(page.locator('[data-filtro="PENDENTE"]')).toHaveClass(/ativa/);
});
