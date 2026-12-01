import { test, expect } from '@playwright/test';
import { cadastrar, cartao, prefixoUnico } from '../helpers.js';

test('RF-02: priorizar e remover prioridade pelo botão do cartão', async ({ page }) => {
  const prefixo = prefixoUnico();
  const tituloA = `${prefixo} - Primeira`;
  const tituloB = `${prefixo} - Segunda`;

  await page.goto('/');
  await cadastrar(page, { titulo: tituloA });
  await cadastrar(page, { titulo: tituloB });

  const itemB = cartao(page, tituloB);
  await expect(itemB.locator('.etiqueta.prioridade')).toHaveCount(0);

  await itemB.getByRole('button', { name: 'Priorizar' }).click();
  await expect(page.locator('#mensagem')).toHaveText('Tarefa marcada como prioridade.');
  await expect(cartao(page, tituloB).locator('.etiqueta.prioridade')).toHaveText('Prioridade');
  await expect(cartao(page, tituloB)).toHaveClass(/prioritaria/);

  const titulosPrioritarias = await page.locator('#lista-tarefas > li.tarefa h3').allTextContents();
  expect(titulosPrioritarias.filter(titulo => titulo.startsWith(prefixo))).toEqual([tituloB, tituloA]);

  await cartao(page, tituloB).getByRole('button', { name: 'Remover prioridade' }).click();
  await expect(page.locator('#mensagem')).toHaveText('Prioridade removida.');
  await expect(cartao(page, tituloB).locator('.etiqueta.prioridade')).toHaveCount(0);
  await expect(cartao(page, tituloB)).not.toHaveClass(/prioritaria/);

  const titulosNormais = await page.locator('#lista-tarefas > li.tarefa h3').allTextContents();
  expect(titulosNormais.filter(titulo => titulo.startsWith(prefixo))).toEqual([tituloA, tituloB]);
});
