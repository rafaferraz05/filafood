import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';

// F11: fila de preparo na cozinha e prazo prometido. No seed de Boa Viagem os hambúrgueres são da
// Chapa (capacidade 4), o Forno está inativo e a Batata Rústica não tem configuração de preparo.

async function adicionar(page: Page, produto: RegExp, quantidade: string) {
  await page.locator('#produto-do-pedido').click();
  await page.getByRole('option', { name: produto }).click();
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill(quantidade);
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
}

async function enviarHamburgueres(page: Page) {
  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da cozinha');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  await adicionar(page, /Hambúrguer Duplo · Boa Viagem$/, '1');
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByText('enviado', { exact: true })).toBeVisible();
  return (await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).innerText()).replace('Pedido ', '');
}

function cartao(page: Page, titulo: string) {
  return page.locator('.card').filter({ has: page.locator('.card-titulo').getByText(titulo, { exact: true }) });
}

test('F11: o pedido entra na fila com prazo, o início dá baixa e o último item pronto conclui', async ({ page, browser, baseURL }) => {
  const cozinha = await browser.newPage({ baseURL });
  try {
    const numero = await enviarHamburgueres(page);
    await expect(page.getByText(/^Prazo prometido pela cozinha: \d{2}:\d{2}\.$/)).toBeVisible();

    await cozinha.goto('/fila-de-preparo');
    await expect(cozinha.getByRole('heading', { name: 'Fila de preparo', exact: true })).toBeVisible();
    const naFila = cartao(cozinha, 'Fila de preparo').getByRole('row').filter({ hasText: numero });
    await expect(naFila).toContainText('entrega');
    await expect(naFila).toContainText('Chapa: 1 Hambúrguer Clássico, 1 Hambúrguer Duplo');

    // A fila da estação mostra só os pedidos com item nela, na mesma ordem da fila geral.
    await cozinha.locator('#estacao-da-fila').click();
    await cozinha.getByRole('option', { name: 'Fritadeira', exact: true }).click();
    await expect(cozinha.getByRole('heading', { name: 'Fila da Fritadeira' })).toBeVisible();
    await expect(cozinha.getByRole('row').filter({ hasText: numero })).toHaveCount(0);
    await cozinha.goto('/fila-de-preparo');
    await expect(cozinha.getByRole('heading', { name: 'Fila de preparo', exact: true })).toBeVisible();

    await naFila.getByRole('button', { name: 'Iniciar preparo' }).click();
    await expect(cozinha.getByText(new RegExp(`^Preparo do ${numero} iniciado às`))).toBeVisible();
    await expect(naFila).toHaveCount(0);
    const emPreparo = cartao(cozinha, 'Itens em preparo').getByRole('row').filter({ hasText: numero });
    await expect(emPreparo).toHaveCount(2);

    await emPreparo.filter({ hasText: 'Hambúrguer Clássico' }).getByRole('button', { name: 'Marcar pronto' }).click();
    await expect(cozinha.getByText(`1 Hambúrguer Clássico do ${numero} pronto na Chapa.`)).toBeVisible();
    await page.reload();
    await expect(page.getByText('em preparo', { exact: true })).toBeVisible();

    await emPreparo.filter({ hasText: 'Hambúrguer Duplo' }).getByRole('button', { name: 'Marcar pronto' }).click();
    await expect(cozinha.getByText(`Último item pronto: o pedido ${numero} foi concluído.`)).toBeVisible();
    await expect(emPreparo).toHaveCount(0);
    await page.reload();
    await expect(page.getByText('concluído', { exact: true })).toBeVisible();

    await cozinha.goto('/painel-da-cozinha');
    await expect(cartao(cozinha, 'Conclusão real e prazo').getByRole('row').filter({ hasText: numero })).toBeVisible();
    await expect(cartao(cozinha, 'Carga por estação').getByRole('row').filter({ hasText: 'Forno' }))
      .toContainText('(inativa)');
  } finally {
    await cozinha.close();
  }
});

test('F11: a estação com itens na fila não é desativada e o cadastro recusa nome repetido', async ({ page, browser, baseURL }) => {
  const cliente = await browser.newPage({ baseURL });
  try {
    await enviarHamburgueres(cliente);
    await page.goto('/estacoes');
    await expect(page.getByRole('heading', { name: 'Estações', exact: true })).toBeVisible();
    const chapa = page.getByRole('row').filter({ hasText: /^Chapa/ });
    await chapa.getByRole('button', { name: 'Desativar' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Desativar estação' }).click();
    await expect(page.getByRole('alert')).toHaveText(
      'A Chapa não foi desativada: a estação tem itens na fila e não pode ser desativada.');
    await expect(chapa).toContainText('ativa');

    await page.getByRole('button', { name: 'Nova estação' }).click();
    const dialogo = page.getByRole('dialog');
    await dialogo.getByRole('textbox', { name: 'Nome' }).fill('chapa');
    await dialogo.getByRole('textbox', { name: 'Capacidade' }).fill('2');
    await dialogo.getByRole('button', { name: 'Salvar estação' }).click();
    await expect(dialogo.getByRole('alert')).toHaveText('já existe estação com este nome na unidade');
    const nome = `Grelha ${Date.now().toString().slice(-5)}`;
    await dialogo.getByRole('textbox', { name: 'Nome' }).fill(nome);
    await dialogo.getByRole('textbox', { name: 'Capacidade' }).fill('0');
    await dialogo.getByRole('button', { name: 'Salvar estação' }).click();
    await expect(dialogo.getByRole('alert')).toHaveText('a capacidade deve ser maior que zero');
    await dialogo.getByRole('textbox', { name: 'Capacidade' }).fill('2');
    await dialogo.getByRole('button', { name: 'Salvar estação' }).click();
    await expect(page.getByText(`Estação ${nome} cadastrada.`)).toBeVisible();

    const nova = page.getByRole('row').filter({ hasText: nome });
    await nova.getByRole('button', { name: 'Desativar' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Desativar estação' }).click();
    await expect(nova).toContainText('inativa');
    await nova.getByRole('button', { name: 'Reativar' }).click();
    await expect(page.getByText(`Estação ${nome} reativada.`)).toBeVisible();
  } finally {
    await cliente.close();
  }
});

test('F11: produto sem preparo configurado não é vendido e estação inativa não recebe produto', async ({ page }) => {
  await page.goto('/preparo-dos-produtos');
  const rustica = page.getByRole('row').filter({ hasText: 'Batata Rústica' });
  await expect(rustica).toContainText('sem configuração');
  await expect(page.getByRole('row').filter({ hasText: 'Hambúrguer Clássico' })).toContainText('pode ser vendido');

  await rustica.getByRole('button', { name: 'Configurar' }).click();
  const dialogo = page.getByRole('dialog');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('escolha a estação do produto');
  await dialogo.getByLabel('Estação').click();
  await page.getByRole('option', { name: 'Forno (inativa)' }).click();
  await dialogo.getByRole('textbox', { name: 'Tempo de preparo (min)' }).fill('12');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('a estação Forno está inativa');
  await dialogo.getByRole('button', { name: 'Cancelar' }).click();

  // No envio, a ficha técnica (F1 RN 2) é conferida antes da configuração (F11 RN 2); nada é gravado.
  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da batata');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
  await adicionar(page, /Batata Rústica · Boa Viagem$/, '1');
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByRole('alert')).toHaveText('o produto Batata Rústica não tem ficha técnica na unidade');
  await expect(page.getByRole('heading', { name: 'Meu pedido', exact: true })).toBeVisible();
});
