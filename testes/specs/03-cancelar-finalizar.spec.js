import { test, expect } from '@playwright/test';
import { cadastrar, cancelar, cartao, finalizar, prefixoUnico, selecionarAba } from '../helpers.js';

test('RF-03 e RF-04: cancelar com confirmação e finalizar tarefas', async ({ page }) => {
  const prefixo = prefixoUnico();
  const tituloCancelada = `${prefixo} - Cancelar`;
  const tituloFinalizada = `${prefixo} - Finalizar`;

  await page.goto('/');
  await cadastrar(page, { titulo: tituloCancelada });
  await cadastrar(page, { titulo: tituloFinalizada });

  await cancelar(page, tituloCancelada);
  await selecionarAba(page, 'CANCELADA');
  await expect(cartao(page, tituloCancelada).locator('.etiqueta.cancelada')).toHaveText('Cancelada');
  await expect(cartao(page, tituloCancelada)).toHaveClass(/encerrada/);
  await expect(cartao(page, tituloCancelada).getByRole('button')).toHaveCount(0);
  await expect(cartao(page, tituloFinalizada)).toHaveCount(0);

  await selecionarAba(page, 'PENDENTE');
  await finalizar(page, tituloFinalizada);
  await selecionarAba(page, 'FINALIZADA');
  await expect(cartao(page, tituloFinalizada).locator('.etiqueta.finalizada')).toHaveText('Finalizada');
  await expect(cartao(page, tituloFinalizada)).toHaveClass(/encerrada/);
  await expect(cartao(page, tituloFinalizada).getByRole('button')).toHaveCount(0);
  await expect(cartao(page, tituloFinalizada).locator('.meta')).toContainText('Finalizada em');
  await expect(cartao(page, tituloCancelada)).toHaveCount(0);
});
