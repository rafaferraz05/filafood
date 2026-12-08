import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';

// F10: pedido com cupom de desconto e cálculo do total. Preços vigentes do seed de Boa Viagem:
// Clássico R$ 27,90 (período promocional da F6) e Duplo R$ 39,90; a zona Boa Viagem cobra R$ 6,00
// e isenta a partir de R$ 40,00.

async function adicionar(page: Page, produto: RegExp, quantidade: string) {
  await page.locator('#produto-do-pedido').click();
  await page.getByRole('option', { name: produto }).click();
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill(quantidade);
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
}

async function preencherEntrega(page: Page, nome: string) {
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill(nome);
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
}

async function aplicarCupom(page: Page, codigo: string) {
  await page.getByRole('textbox', { name: 'Código do cupom' }).fill(codigo);
  await page.getByRole('button', { name: 'Aplicar cupom' }).click();
}

function kpi(page: Page, rotulo: string) {
  return page.locator('.kpi').filter({ has: page.locator('.kpi-rotulo').getByText(rotulo, { exact: true }) })
    .locator('.kpi-valor');
}

function linhaDoCupom(page: Page, codigo: string) {
  return page.getByRole('row').filter({ has: page.getByText(codigo, { exact: true }) });
}

async function usosDoCupom(page: Page, codigo: string) {
  await page.goto('/cupons');
  const texto = await linhaDoCupom(page, codigo).getByRole('cell').nth(4).innerText();
  return Number(texto.split(' de ')[0]);
}

test('F10: cupom aplicado no envio grava valores e uso, e o cancelamento do gestor libera o uso', async ({ page, browser, baseURL }) => {
  const gestor = await browser.newPage({ baseURL });
  try {
    const usosAntes = await usosDoCupom(gestor, 'FILA10');

    await page.goto('/meu-pedido');
    await preencherEntrega(page, 'Cliente do cupom');
    await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
    await expect(kpi(page, 'Subtotal')).toHaveText('R$ 27,90');
    await expect(kpi(page, 'Taxa estimada')).toHaveText('R$ 6,00');
    await expect(kpi(page, 'Total')).toHaveText('R$ 33,90');

    // RN 3: o primeiro critério violado é o motivo; o pedido segue sem desconto.
    await aplicarCupom(page, 'fila10');
    await expect(page.getByText('o subtotal não atinge o valor mínimo do cupom')).toBeVisible();
    await expect(kpi(page, 'Desconto')).toHaveText('R$ 0,00');

    await adicionar(page, /Hambúrguer Duplo · Boa Viagem$/, '1');
    await aplicarCupom(page, 'FILA10');
    await expect(page.getByText('FILA10 aplicado')).toBeVisible();
    await expect(kpi(page, 'Subtotal')).toHaveText('R$ 67,80');
    await expect(kpi(page, 'Desconto')).toHaveText('− R$ 10,00');
    await expect(kpi(page, 'Valor do pedido')).toHaveText('R$ 57,80');
    await expect(kpi(page, 'Taxa estimada')).toHaveText('R$ 0,00');
    await expect(kpi(page, 'Total')).toHaveText('R$ 57,80');

    await page.getByRole('button', { name: 'Enviar pedido' }).click();
    await expect(page.getByRole('heading', { name: 'Detalhe do pedido' })).toBeVisible();
    await expect(page.getByText('enviado', { exact: true })).toBeVisible();
    await expect(kpi(page, 'Valor do pedido')).toHaveText('R$ 57,80');
    await expect(page.getByText(/^Cupom FILA10 aplicado/)).toBeVisible();
    await expect(page.getByText(/^Prazo prometido pela cozinha: \d{2}:\d{2}\.$/)).toBeVisible();
    const numero = (await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).innerText()).replace('Pedido ', '');
    expect(await usosDoCupom(gestor, 'FILA10')).toBe(usosAntes + 1);

    await gestor.goto('/pedidos');
    const linha = gestor.getByRole('row').filter({ hasText: numero });
    await expect(linha).toContainText('FILA10');
    await expect(linha).toContainText('R$ 57,80');
    await linha.getByRole('button', { name: 'Detalhar' }).click();
    await expect(gestor.getByRole('heading', { name: `Pedido ${numero}` })).toBeVisible();
    await expect(gestor.getByRole('row').filter({ hasText: 'Hambúrguer Duplo' })).toContainText('R$ 39,90');

    // RN 6: o gestor cancela com motivo; o motivo vai para o histórico e o uso do cupom é liberado.
    await gestor.goto('/pedidos');
    await linha.getByRole('button', { name: 'Cancelar' }).click();
    const dialogo = gestor.getByRole('dialog');
    await dialogo.getByRole('button', { name: 'Confirmar cancelamento' }).click();
    await expect(dialogo.getByRole('alert')).toHaveText('informe o motivo do cancelamento');
    await dialogo.getByRole('textbox', { name: 'Motivo do cancelamento' }).fill('cliente desistiu por telefone');
    await dialogo.getByRole('button', { name: 'Confirmar cancelamento' }).click();
    await expect(gestor.getByText(`Pedido ${numero} cancelado. Motivo registrado no histórico.`)).toBeVisible();
    await expect(linha).toContainText('cancelado');
    expect(await usosDoCupom(gestor, 'FILA10')).toBe(usosAntes);

    await page.reload();
    await expect(page.getByText('cancelado', { exact: true })).toBeVisible();
    await expect(page.getByText('cliente desistiu por telefone')).toBeVisible();
  } finally {
    await gestor.close();
  }
});

test('F10: retirada não tem taxa e os cupons inválidos são recusados com o motivo', async ({ page }) => {
  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da retirada');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
  await page.locator('#modalidade-do-pedido').click();
  await page.getByRole('option', { name: 'Retirada na unidade', exact: true }).click();
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  await expect(kpi(page, 'Taxa estimada')).toHaveText('—');
  await expect(kpi(page, 'Total')).toHaveText('R$ 27,90');

  await aplicarCupom(page, 'PRIMAVERA');
  await expect(page.getByText('o cupom está desativado')).toBeVisible();
  await aplicarCupom(page, 'VERAO25');
  await expect(page.getByText('o cupom está fora da validade')).toBeVisible();
  await aplicarCupom(page, 'CENTRO15');
  await expect(page.getByText('o cupom não vale nesta unidade')).toBeVisible();
  await aplicarCupom(page, 'NAOEXISTE');
  await expect(page.getByText('cupom não encontrado')).toBeVisible();

  await page.getByRole('textbox', { name: 'Código do cupom' }).fill('');
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByRole('heading', { name: 'Detalhe do pedido' })).toBeVisible();
  await expect(page.getByText('Endereço: retirada na unidade', { exact: true })).toBeVisible();
  await expect(kpi(page, 'Taxa estimada')).toHaveText('—');
  await expect(kpi(page, 'Total')).toHaveText('R$ 27,90');
});

test('F10: o gestor cadastra, desativa e reativa um cupom com código único', async ({ page }) => {
  const codigo = `E2E${Date.now().toString().slice(-6)}`;
  await page.goto('/cupons');
  await expect(page.getByRole('heading', { name: 'Cupons', exact: true })).toBeVisible();
  await expect(linhaDoCupom(page, 'VERAO25')).toContainText('expirado');

  await page.getByRole('button', { name: 'Novo cupom' }).click();
  const dialogo = page.getByRole('dialog');
  await dialogo.getByRole('textbox', { name: 'Código' }).fill('fila10');
  await dialogo.getByRole('textbox', { name: 'Valor', exact: true }).fill('5,00');
  await dialogo.getByRole('textbox', { name: 'Válido de' }).fill('01/01/2026');
  await dialogo.getByRole('textbox', { name: 'Válido até' }).fill('31/12/2030');
  await dialogo.getByRole('textbox', { name: 'Limite total de usos' }).fill('50');
  await dialogo.getByText('Boa Viagem', { exact: true }).click();
  await dialogo.getByRole('button', { name: 'Salvar cupom' }).click();
  await expect(dialogo.getByRole('alert')).toHaveText('já existe cupom com este código');

  await dialogo.getByRole('textbox', { name: 'Código' }).fill(codigo.toLowerCase());
  await dialogo.getByRole('button', { name: 'Salvar cupom' }).click();
  await expect(page.getByText(`Cupom cadastrado: ${codigo}.`)).toBeVisible();
  const linha = linhaDoCupom(page, codigo);
  await expect(linha).toContainText('ativo');
  await expect(linha).toContainText('0 de 50');

  await linha.getByRole('button', { name: 'Desativar' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Desativar cupom' }).click();
  await expect(linha).toContainText('desativado');
  await linha.getByRole('button', { name: 'Reativar' }).click();
  await expect(page.getByText(`Cupom ${codigo} reativado.`)).toBeVisible();
  await expect(linha).toContainText('ativo');
});
