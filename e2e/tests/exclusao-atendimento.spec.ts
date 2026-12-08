import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';

test('F3 e F5: permite excluir funcionário e unidade sem pedidos na fila', async ({ page }) => {
  const unidade = `Unidade exclusão ${randomUUID().slice(0, 8)}`;
  const funcionario = 'Pessoa de teste';
  const dialogo = page.getByRole('dialog');

  await page.goto('/unidades');
  await page.getByRole('button', { name: 'Nova unidade' }).click();
  await dialogo.getByLabel('Nome da unidade').fill(unidade);
  await dialogo.getByLabel('Região de atendimento').fill(unidade);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(page.getByRole('button', { name: unidade, exact: true })).toBeVisible();

  await page.goto('/funcionarios');
  await page.locator('vaadin-select').click();
  await page.getByRole('option', { name: unidade, exact: true }).click();
  await page.getByRole('button', { name: 'Novo funcionário' }).click();
  await dialogo.getByLabel('Nome do funcionário').fill(funcionario);
  await dialogo.locator('vaadin-select').click();
  await page.getByRole('option', { name: 'atendente', exact: true }).click();
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  const linhaFuncionario = page.getByRole('row').filter({ hasText: funcionario });
  await linhaFuncionario.getByRole('button', { name: 'Excluir', exact: true }).click();
  await dialogo.getByRole('button', { name: 'Confirmar exclusão' }).click();
  await expect(page.getByText('Funcionário excluído.')).toBeVisible();
  await page.reload();
  await expect(linhaFuncionario).toHaveCount(0);

  await page.goto('/unidades');
  const linhaUnidade = page.getByRole('row').filter({ hasText: unidade });
  await linhaUnidade.getByRole('button', { name: 'Excluir', exact: true }).click();
  await dialogo.getByRole('button', { name: 'Confirmar exclusão' }).click();
  await expect(page.getByText('Unidade excluída.')).toBeVisible();
  await page.reload();
  await expect(linhaUnidade).toHaveCount(0);
});

test('F3 e F5: com pedido na fila, bloqueia a exclusão da unidade e permite excluir funcionário', async ({ page }) => {
  const nome = `Funcionário da fila ${randomUUID().slice(0, 8)}`;
  const dialogo = page.getByRole('dialog');
  await page.goto('/funcionarios');
  await page.getByRole('button', { name: 'Novo funcionário' }).click();
  await dialogo.getByLabel('Nome do funcionário').fill(nome);
  await dialogo.locator('vaadin-select').click();
  await page.getByRole('option', { name: 'atendente', exact: true }).click();
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(page.getByRole('button', { name: nome, exact: true })).toBeVisible();

  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente do teste de exclusão');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100, Boa Viagem');
  await expect(page.getByRole('textbox', { name: 'Região de entrega' })).toHaveValue('Boa Viagem');
  await page.locator('#produto-do-pedido').click();
  await page.getByRole('option', { name: /Hambúrguer Clássico · Boa Viagem$/ }).click();
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill('1');
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByText('enviado', { exact: true })).toBeVisible();
  const detalhe = page.url();

  try {
    await page.goto('/unidades');
    const unidade = page.getByRole('row').filter({ has: page.getByRole('button', { name: 'Boa Viagem', exact: true }) });
    await unidade.getByRole('button', { name: 'Excluir', exact: true }).click();
    await dialogo.getByRole('button', { name: 'Confirmar exclusão' }).click();
    await expect(dialogo.getByRole('alert')).toHaveText('a unidade tem pedidos na fila');

    await page.goto('/funcionarios');
    const funcionario = page.getByRole('row').filter({ hasText: nome });
    await funcionario.getByRole('button', { name: 'Excluir', exact: true }).click();
    await dialogo.getByRole('button', { name: 'Confirmar exclusão' }).click();
    await expect(page.getByText('Funcionário excluído.')).toBeVisible();
    await expect(funcionario).toHaveCount(0);
    await page.goto(detalhe);
    await expect(page.getByText('enviado', { exact: true })).toBeVisible();
  } finally {
    await page.goto(detalhe);
    await page.getByRole('button', { name: 'Cancelar pedido', exact: true }).click();
    await dialogo.getByRole('button', { name: 'Confirmar cancelamento' }).click();
    await expect(page.getByText('cancelado', { exact: true })).toBeVisible();
  }
});
