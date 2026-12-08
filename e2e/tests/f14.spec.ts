import { expect, test } from '@playwright/test';

test('F14: acompanha a senha no histórico e confirma a retirada após o preparo', async ({ page }) => {
  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da F14');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
  await page.locator('#modalidade-do-pedido').click();
  await page.getByRole('option', { name: 'Retirada na unidade', exact: true }).click();
  await page.locator('#produto-do-pedido').click();
  await page.getByRole('option', { name: /Hambúrguer Clássico · Boa Viagem$/ }).click();
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill('1');
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  await page.getByRole('button', { name: 'Enviar pedido' }).click();

  await expect(page.getByRole('heading', { name: 'Detalhe do pedido' })).toBeVisible();
  const titulo = await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).innerText();
  const numero = titulo.replace('Pedido ', '');
  const senhaEmPreparo = page.getByText(/^Senha \d+ · em preparo$/);
  await expect(senhaEmPreparo).toBeVisible();
  const senha = (await senhaEmPreparo.innerText()).split(' ')[1];

  await page.goto('/meus-pedidos');
  const historico = page.getByRole('row').filter({ hasText: numero });
  await expect(historico.getByText(`Senha ${senha} · em preparo`)).toBeVisible();
  await historico.getByRole('link', { name: 'Ver pedido' }).click();
  await expect(senhaEmPreparo).toBeVisible();
  const detalhe = page.url();

  await page.goto('/retirada');
  await expect(page.getByRole('heading', { name: 'Retirada de pedidos' })).toBeVisible();
  const chamada = page.getByRole('row').filter({ hasText: numero });
  await expect(chamada).toHaveCount(0);

  await page.goto('/preparo');
  await page.locator('#seletor-pedido-preparo').click();
  await page.getByRole('option', { name: new RegExp(numero) }).click();
  await expect(page.getByText(`Itens do pedido ${numero}`, { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
  await expect(page.getByText('Preparo iniciado e insumos baixados.')).toBeVisible();
  await page.getByRole('button', { name: 'Concluir preparo' }).click();
  await expect(page.getByText('Preparo concluído.', { exact: true })).toBeVisible();

  await page.goto(detalhe);
  await expect(page.getByText(`Senha ${senha} · pronto: apresente a senha na unidade`)).toBeVisible();
  await page.goto('/retirada');
  await expect(chamada.getByRole('cell', { name: senha, exact: true })).toBeVisible();
  await chamada.getByRole('button', { name: 'Entregar produto' }).click();
  await expect(page.getByText(`Produto entregue para a senha ${senha}.`)).toBeVisible();
  await expect(chamada).toHaveCount(0);

  await page.goto(detalhe);
  await expect(page.getByText(`Senha ${senha} · retirado`)).toBeVisible();
});
