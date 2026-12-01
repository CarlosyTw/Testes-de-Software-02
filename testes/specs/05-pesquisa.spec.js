import { test, expect } from '@playwright/test';
import { cadastrar, cartao, finalizar, pesquisar, prefixoUnico, selecionarAba } from '../helpers.js';

test('RF-07: pesquisar por título, descrição, id e status e filtrar por prioridade', async ({ page }) => {
  const prefixo = prefixoUnico();
  const tituloPrioritaria = `${prefixo} - Relatorio mensal`;
  const tituloNormal = `${prefixo} - Compras do mercado`;

  await page.goto('/');
  await cadastrar(page, {
    titulo: tituloPrioritaria,
    descricao: `Planejamento trimestral ${prefixo}`,
    prioridade: true
  });
  await cadastrar(page, { titulo: tituloNormal, descricao: 'Lista de mercado' });

  const busca = page.locator('#busca');
  await pesquisar(page, 'relatorio mensal');
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  await expect(cartao(page, tituloNormal)).toHaveCount(0);

  await pesquisar(page, 'lista de mercado');
  await expect(cartao(page, tituloNormal)).toHaveCount(1);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(0);

  await pesquisar(page, prefixo);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  const textoMeta = await cartao(page, tituloPrioritaria).locator('.meta').textContent();
  const id = textoMeta.match(/#(\d+)/)[1];
  await pesquisar(page, id);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  await expect(cartao(page, tituloNormal)).toHaveCount(0);

  await selecionarAba(page, 'TODAS');
  await pesquisar(page, prefixo);
  await expect(cartao(page, tituloNormal)).toHaveCount(1);
  await finalizar(page, tituloNormal);
  await pesquisar(page, 'finalizada');
  await expect(cartao(page, tituloNormal)).toHaveCount(1);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(0);

  await pesquisar(page, prefixo);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  await page.locator('#filtro-prioridade').selectOption('true');
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  await expect(cartao(page, tituloNormal)).toHaveCount(0);

  await page.locator('#filtro-prioridade').selectOption('false');
  await expect(cartao(page, tituloNormal)).toHaveCount(1);
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(0);

  await page.locator('#limpar').click();
  await expect(cartao(page, tituloPrioritaria)).toHaveCount(1);
  await expect(cartao(page, tituloNormal)).toHaveCount(1);
  await expect(busca).toHaveValue('');
  await expect(page.locator('#filtro-prioridade')).toHaveValue('');
});
