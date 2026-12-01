import { expect, test } from '@playwright/test';

test.describe.configure({ mode: 'serial' });

test('F1: remover insumo da ficha técnica reflete na tabela', async ({ page }) => {
  await page.goto('/ficha-tecnica');
  await expect(page.getByRole('heading', { name: 'Ficha técnica' })).toBeVisible();

  const linhaTomate = page.locator('tbody tr').filter({ hasText: 'Tomate' }).first();
  await expect(linhaTomate).toBeVisible();

  const remover = linhaTomate.locator('button[id^="remover-"]');
  await expect(remover).toBeVisible();
  await remover.click();

  await expect(page.locator('tbody tr').filter({ hasText: 'Tomate' })).toHaveCount(0);
  await expect(page.getByText('Item removido da ficha.')).toBeVisible();
});

test('F1: preparo lista pedidos com o rótulo aguardando preparo', async ({ page }) => {
  await page.goto('/preparo');
  await expect(page.getByRole('heading', { name: 'Preparo do pedido' })).toBeVisible();
  await expect(page.locator('tbody tr').filter({ hasText: '#1336' })).toBeVisible();
  await expect(page.locator('tbody tr').filter({ hasText: '#1335' })).toBeVisible();
  await expect(page.getByText('aguardando preparo').first()).toBeVisible();
});

test('F2: escolher entregador/entrega e registrar retirada e entrega', async ({ page }) => {
  await page.goto('/minhas-entregas');
  await expect(page.getByRole('heading', { name: 'Minhas entregas' })).toBeVisible();

  await page.locator('#seletor-entregador').click();
  await page.getByRole('option', { name: 'Ana Paula Lima' }).click();

  await page.locator('#seletor-entrega').click();
  await page.getByRole('option', { name: /despachada/ }).first().click();

  await page.locator('#btn-registrar-retirada').click();
  await expect(page.getByText('Retirada registrada. A entrega está em rota.')).toBeVisible();

  await page.locator('#recebedor-entrega').fill('Maria');
  await page.locator('#btn-registrar-entrega').click();
  await expect(page.getByText('Entrega registrada.')).toBeVisible();
});

test('F1→F2: concluir o preparo coloca o pedido no despacho', async ({ page }) => {
  await page.goto('/preparo');
  await page.locator('#seletor-pedido-preparo').click();
  await page.getByRole('option', { name: /#1336/ }).click();
  await expect(page.getByText('Itens do pedido #1336')).toBeVisible();

  await page.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
  await expect(page.getByText('Preparo iniciado e insumos baixados.')).toBeVisible();
  await page.getByRole('button', { name: 'Concluir preparo' }).click();
  await expect(page.getByText('Preparo concluído.')).toBeVisible();

  await page.goto('/despacho');
  await expect(page.getByText('#1336').first()).toBeVisible();
});

test('F2: despacho automático mantém a tela consistente', async ({ page }) => {
  await page.goto('/despacho');
  await expect(page.getByRole('heading', { name: 'Despacho e entregas' })).toBeVisible();
  await expect(page.getByText(/na fila|Nenhum pedido na fila/).first()).toBeVisible();
  await expect(page.getByText('Entregas em andamento', { exact: true })).toBeVisible();
});
