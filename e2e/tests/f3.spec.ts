import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test('F3: edição e recarga preservam cadastro, região e pausa da unidade', async ({ page }) => {
  const nome = `Unidade teste ${randomUUID().slice(0, 8)}`;
  const nomeEditado = `${nome} Sul`;
  const regiao = `Região ${nome.slice(-8)}`;
  const cobertura = `Bairro ${nome.slice(-8)}`;
  const motivo = 'Manutenção da cozinha';
  const dialogo = page.getByRole('dialog');
  const linha = page.getByRole('row').filter({ hasText: nome });

  await page.goto('/unidades');
  await expect(page.getByRole('heading', { name: 'Unidades', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Nova unidade' }).click();
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('informe o nome da unidade');
  await dialogo.getByLabel('Nome da unidade').fill(nome);
  await dialogo.getByLabel('Região de atendimento').fill(regiao);
  await dialogo.getByLabel('Regiões adicionais').fill(`${cobertura}, ${cobertura.toUpperCase()}, ${regiao}`);
  await dialogo.getByLabel('Telefone', { exact: true }).fill('telefone inválido');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('informe telefone com DDD e 10 ou 11 algarismos');
  await dialogo.getByLabel('Telefone', { exact: true }).fill('(81) 99999-1234');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(linha.getByText('disponível', { exact: true })).toBeVisible();
  const id = await linha.locator('td').first().innerText();

  await linha.getByRole('button', { name: 'Pausar' }).click();
  await dialogo.getByRole('button', { name: 'Confirmar pausa' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('informe o motivo de pausa');
  await dialogo.getByLabel('Motivo de pausa').fill(motivo);
  await dialogo.getByRole('button', { name: 'Confirmar pausa' }).click();
  await expect(linha.getByText('pausado', { exact: true })).toBeVisible();

  await linha.getByRole('button', { name: 'Editar' }).click();
  await dialogo.getByLabel('Nome da unidade').fill(nomeEditado);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(linha.getByRole('button', { name: nomeEditado })).toBeVisible();

  await page.reload();
  await page.getByRole('textbox', { name: 'Buscar por nome ou região' }).fill(regiao);
  await expect(page.locator('tbody tr')).toHaveCount(1);
  await expect(linha.locator('td').first()).toHaveText(id);
  await expect(linha.getByText('pausado', { exact: true })).toBeVisible();
  await linha.getByRole('button', { name: nomeEditado }).click();
  await expect(dialogo.getByText(`Regiões adicionais: ${cobertura}`, { exact: true })).toBeVisible();
  await expect(dialogo.getByText(`Motivo de pausa: ${motivo}`)).toBeVisible();
  await dialogo.getByRole('button', { name: 'Fechar' }).click();

  await linha.getByRole('button', { name: 'Retomar' }).click();
  await expect(linha.getByText('disponível', { exact: true })).toBeVisible();
  await linha.getByRole('button', { name: nomeEditado }).click();
  await expect(dialogo.getByText(/Motivo de pausa/)).toHaveCount(0);
  await dialogo.getByRole('button', { name: 'Fechar' }).click();

  await linha.getByRole('button', { name: 'Desativar' }).click();
  await dialogo.getByRole('button', { name: 'Confirmar desativação' }).click();
  await expect(linha.getByText('inativa', { exact: true })).toBeVisible();
  await linha.getByRole('button', { name: 'Reativar' }).click();
  await expect(linha.getByText('disponível', { exact: true })).toBeVisible();
});
