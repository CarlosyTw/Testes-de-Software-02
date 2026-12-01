import { test, expect } from '@playwright/test';
import { cadastrar, cancelar, cartao, finalizar, pesquisar, prefixoUnico, selecionarAba } from '../helpers.js';

test('RF-05 e RF-06: listar tarefas nas abas Pendentes, Finalizadas, Canceladas e Todas', async ({ page }) => {
  const prefixo = prefixoUnico();
  const tituloPendente = `${prefixo} - Pendente`;
  const tituloFinalizada = `${prefixo} - Finalizada`;
  const tituloCancelada = `${prefixo} - Cancelada`;

  await page.goto('/');
  await cadastrar(page, { titulo: tituloPendente });
  await cadastrar(page, { titulo: tituloFinalizada });
  await cadastrar(page, { titulo: tituloCancelada });
  await finalizar(page, tituloFinalizada);
  await cancelar(page, tituloCancelada);

  await pesquisar(page, prefixo);
  await expect(cartao(page, tituloPendente)).toHaveCount(1);

  await expect(page.locator('#contador')).toHaveText('1 tarefa encontrada');
  await expect(cartao(page, tituloFinalizada)).toHaveCount(0);
  await expect(cartao(page, tituloCancelada)).toHaveCount(0);

  await selecionarAba(page, 'FINALIZADA');
  await expect(page.locator('#contador')).toHaveText('1 tarefa encontrada');
  await expect(cartao(page, tituloFinalizada)).toHaveCount(1);
  await expect(cartao(page, tituloPendente)).toHaveCount(0);

  await selecionarAba(page, 'CANCELADA');
  await expect(page.locator('#contador')).toHaveText('1 tarefa encontrada');
  await expect(cartao(page, tituloCancelada)).toHaveCount(1);
  await expect(cartao(page, tituloFinalizada)).toHaveCount(0);

  await selecionarAba(page, 'TODAS');
  await expect(page.locator('#contador')).toHaveText('3 tarefas encontradas');
  await expect(cartao(page, tituloPendente)).toHaveCount(1);
  await expect(cartao(page, tituloFinalizada)).toHaveCount(1);
  await expect(cartao(page, tituloCancelada)).toHaveCount(1);
  await expect(page.locator('#vazio')).toBeHidden();
});
