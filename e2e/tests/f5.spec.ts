import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test('F5: mantém funcionários na unidade e bloqueia a edição aberta em outra unidade', async ({ page, context, browser, baseURL }) => {
  const nome = `Funcionário teste ${randomUUID().slice(0, 8)}`;
  const nomeEditado = `${nome} edição`;
  const dialogo = page.getByRole('dialog');
  const linha = page.getByRole('row').filter({ hasText: nome });

  await page.goto('/funcionarios');
  await expect(page.getByRole('heading', { name: 'Funcionários', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Ana', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Novo funcionário' }).click();
  await dialogo.getByLabel('Nome do funcionário').fill('A'.repeat(101));
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('o nome do funcionário deve ter até 100 caracteres');
  await dialogo.getByLabel('Nome do funcionário').fill(nome);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('escolha gestor, atendente ou cozinheiro');
  await dialogo.locator('vaadin-select').click();
  await page.getByRole('option', { name: 'atendente', exact: true }).click();
  await dialogo.getByLabel('Telefone', { exact: true }).fill('81 ABC');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('informe telefone com DDD e 10 ou 11 algarismos');
  await dialogo.getByLabel('Telefone', { exact: true }).fill('(81) 98888-0000');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(linha.getByText('ativo', { exact: true })).toBeVisible();
  const id = await linha.locator('td').first().innerText();

  await linha.getByRole('button', { name: 'Editar' }).click();
  await dialogo.getByLabel('Nome do funcionário').fill(nomeEditado);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(linha.getByRole('button', { name: nomeEditado })).toBeVisible();
  await page.reload();
  await page.getByRole('textbox', { name: 'Buscar por nome' }).fill(nome);
  await expect(page.locator('tbody tr')).toHaveCount(1);
  await expect(linha.locator('td').first()).toHaveText(id);
  await linha.getByRole('button', { name: nomeEditado }).click();
  await expect(dialogo.getByText('Unidade: Boa Viagem')).toBeVisible();
  await expect(dialogo.getByText('Telefone: (81) 98888-0000')).toBeVisible();
  await dialogo.getByRole('button', { name: 'Fechar' }).click();

  await linha.getByRole('button', { name: 'Desativar' }).click();
  await dialogo.getByRole('button', { name: 'Confirmar desativação' }).click();
  await expect(linha.getByText('inativo', { exact: true })).toBeVisible();
  await linha.getByRole('button', { name: 'Reativar' }).click();
  await expect(linha.getByText('ativo', { exact: true })).toBeVisible();

  await linha.getByRole('button', { name: 'Editar' }).click();
  await dialogo.getByLabel('Nome do funcionário').fill('Edição de outra unidade');
  const outraAba = await context.newPage();
  await outraAba.goto('/funcionarios');
  await outraAba.locator('vaadin-select').click();
  await outraAba.getByRole('option', { name: 'Centro', exact: true }).click();
  await expect(outraAba.getByRole('button', { name: 'Carla', exact: true })).toBeVisible();
  await expect(outraAba.getByRole('button', { name: nomeEditado })).toHaveCount(0);

  await page.bringToFront();
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('o gestor só pode acessar funcionários da sua unidade');

  const novaSessao = await browser.newPage({ baseURL });
  try {
    await novaSessao.goto('/funcionarios');
    await expect(novaSessao.getByRole('button', { name: nomeEditado })).toBeVisible();
    await expect(novaSessao.getByRole('button', { name: 'Edição de outra unidade' })).toHaveCount(0);
  } finally {
    await novaSessao.close();
  }
});
