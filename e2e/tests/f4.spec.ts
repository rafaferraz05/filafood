import { expect, test } from '@playwright/test';
import type { Page } from '@playwright/test';

async function adicionar(page: Page, produto: RegExp, quantidade: string) {
  await page.locator('#produto-do-pedido').click();
  await page.getByRole('option', { name: produto }).click();
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill(quantidade);
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
}

async function escolherUnidade(page: Page, nome: string) {
  await page.locator('#unidade-do-pedido').click();
  await page.getByRole('option', { name: nome, exact: true }).click();
}

async function preencherEntrega(page: Page, regiao: string) {
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente de teste');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill(regiao);
}

async function enviarParaBoaViagem(page: Page, quantidade = '1') {
  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, quantidade);
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByText('enviado', { exact: true })).toBeVisible();
  return (await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).innerText()).replace('Pedido ', '');
}

async function selecionarPreparo(cozinha: Page, numero: string) {
  await cozinha.goto('/preparo');
  await cozinha.locator('#seletor-pedido-preparo').click();
  await cozinha.getByRole('option', { name: new RegExp(numero) }).click();
  await expect(cozinha.getByText(`Itens do pedido ${numero}`, { exact: true })).toBeVisible();
}

async function saldos(cozinha: Page) {
  await cozinha.goto('/insumos');
  const celulas = cozinha.locator('tbody tr td:nth-child(2)');
  await expect(celulas.first()).toBeVisible();
  return celulas.allTextContents();
}

function linhaDaUnidade(page: Page, nome: string) {
  return page.getByRole('row').filter({ has: page.getByRole('button', { name: nome, exact: true }) });
}

async function pausar(page: Page, nome: string) {
  const linha = linhaDaUnidade(page, nome);
  await linha.getByRole('button', { name: 'Pausar', exact: true }).click();
  await page.getByRole('textbox', { name: 'Motivo de pausa' }).fill('Teste de indisponibilidade no envio');
  await page.getByRole('button', { name: 'Confirmar pausa' }).click();
  await expect(linha.getByText('pausado', { exact: true })).toBeVisible();
}

async function retomar(page: Page, nome: string) {
  const linha = linhaDaUnidade(page, nome);
  await linha.getByRole('button', { name: 'Retomar', exact: true }).click();
  await expect(linha.getByText('disponível', { exact: true })).toBeVisible();
}

test('F4: monta, envia e consulta o pedido na sessão do cliente', async ({ page, browser, baseURL }) => {
  await page.goto('/meu-pedido');
  await expect(page.getByRole('heading', { name: 'Meu pedido', exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByRole('alert')).toHaveText('informe o nome do cliente');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente de teste');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100, BOA viagem');
  await expect(page.getByRole('textbox', { name: 'Região de entrega' })).toHaveValue('Boa Viagem');

  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '0');
  await expect(page.getByRole('alert')).toHaveText('a quantidade deve ser maior que zero');
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill('2');
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  const linhaClassico = page.getByRole('row').filter({ hasText: 'Hambúrguer Clássico' });
  await expect(linhaClassico.getByRole('cell').nth(1)).toHaveText('2');
  await page.getByRole('textbox', { name: 'Quantidade para adicionar' }).fill('1');
  await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
  await expect(linhaClassico.getByRole('cell').nth(1)).toHaveText('3');
  await linhaClassico.getByRole('button', { name: 'Editar' }).click();
  const dialogo = page.getByRole('dialog');
  await dialogo.getByRole('textbox', { name: 'Nova quantidade' }).fill('2');
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await adicionar(page, /Hambúrguer Duplo · Boa Viagem/, '1');
  await page.getByRole('row').filter({ hasText: 'Hambúrguer Duplo' }).getByRole('button', { name: 'Remover' }).click();
  await expect(page.locator('tbody tr')).toHaveCount(1);

  await page.reload();
  await expect(linhaClassico.getByRole('cell').nth(1)).toHaveText('2');
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByRole('heading', { name: 'Detalhe do pedido' })).toBeVisible();
  await expect(page.getByText('Unidade: Boa Viagem', { exact: true })).toBeVisible();
  await expect(page.getByText('enviado', { exact: true })).toBeVisible();
  const detalhe = page.url();
  const numero = (await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).textContent())?.replace('Pedido ', '') ?? '';

  await page.goto('/meus-pedidos');
  await expect(page.getByText('2 × Hambúrguer Clássico')).toBeVisible();
  await page.getByRole('link', { name: 'Ver pedido' }).click();
  await expect(page).toHaveURL(detalhe);

  await page.goto('/preparo');
  await expect(page.getByRole('row').filter({ hasText: numero })).toContainText('aguardando preparo');
  await expect(page.getByRole('row').filter({ hasText: '#1336' })).toBeVisible();

  const outroCliente = await browser.newPage({ baseURL });
  try {
    await outroCliente.goto('/meus-pedidos');
    await expect(outroCliente.getByText('Nenhum pedido no histórico.')).toBeVisible();
    await outroCliente.goto(detalhe);
    await expect(outroCliente.getByRole('alert')).toHaveText('pedido não encontrado para este cliente');
  } finally {
    await outroCliente.close();
  }
});

test('F4: descarta o rascunho e registra motivo quando a região não é atendida', async ({ page }) => {
  await page.goto('/meu-pedido');
  const endereco = page.getByRole('textbox', { name: 'Endereço de entrega' });
  const regiao = page.getByRole('textbox', { name: 'Região de entrega' });
  await endereco.fill('Rua dos Navegantes, 100, Boa Viagem');
  await expect(regiao).toHaveValue('Boa Viagem');
  await endereco.fill('Rua da Aurora, 100');
  await expect(regiao).toHaveValue('');
  await page.getByRole('textbox', { name: 'CEP', exact: true }).fill('123');
  await page.getByRole('button', { name: 'Consultar CEP' }).click();
  await expect(page.getByRole('alert')).toHaveText('informe um CEP com 8 algarismos');
  await page.getByRole('textbox', { name: 'CEP', exact: true }).clear();
  await preencherEntrega(page, 'Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  await page.getByRole('button', { name: 'Descartar rascunho' }).click();
  await page.getByRole('button', { name: 'Confirmar descarte' }).click();
  await expect(page.getByText('Nenhum item adicionado.')).toBeVisible();
  await expect(page.getByRole('textbox', { name: 'Nome do cliente' })).toHaveValue('');
  await page.goto('/meus-pedidos');
  await expect(page.getByText('Nenhum pedido no histórico.')).toBeVisible();

  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  await regiao.fill('Olinda');
  await expect(page.getByRole('button', { name: 'Adicionar', exact: true })).toBeDisabled();
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  const motivo = 'nenhuma unidade disponível atende a região de entrega';
  await expect(page.getByRole('alert')).toHaveText(motivo);
  await expect(page.getByText('recusado', { exact: true })).toBeVisible();
  await expect(page.getByText('Unidade: Não atribuída')).toBeVisible();
  await page.goto('/meus-pedidos');
  await expect(page.getByRole('row').filter({ hasText: motivo })).toHaveCount(1);
});

test('F4: sem unidades disponíveis, o envio registra o motivo da recusa', async ({ page, context }) => {
  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  const administracao = await context.newPage();
  await administracao.goto('/unidades');
  await pausar(administracao, 'Boa Viagem');
  try {
    await pausar(administracao, 'Pina');
    await page.getByRole('button', { name: 'Enviar pedido' }).click();
    await expect(page.getByRole('alert')).toHaveText('nenhuma unidade disponível atende a região de entrega');
    await expect(page.getByText('recusado', { exact: true })).toBeVisible();
  } finally {
    await retomar(administracao, 'Boa Viagem');
    await retomar(administracao, 'Pina');
    await administracao.close();
  }
});

test('F4: filtra o catálogo e encaminha ao preparo da vizinha que atende a região', async ({ page, context }) => {
  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Centro');
  await expect(page.getByRole('button', { name: 'Adicionar', exact: true })).toBeDisabled();
  await expect(page.getByText('Nenhum produto disponível para esta região e composição.')).toBeVisible();

  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '2');

  const operacao = await context.newPage();
  await operacao.goto('/unidades');
  await pausar(operacao, 'Boa Viagem');
  try {
    await page.getByRole('button', { name: 'Enviar pedido' }).click();
    await expect(page.getByText('Unidade: Pina', { exact: true })).toBeVisible();
    await expect(page.getByText('enviado', { exact: true })).toBeVisible();
    const numero = (await page.locator('.card-titulo').filter({ hasText: 'Pedido #' }).innerText()).replace('Pedido ', '');

    await operacao.goto('/preparo');
    await expect(operacao.getByRole('row').filter({ hasText: numero })).toHaveCount(0);
    await operacao.locator('#seletor-unidade-preparo').click();
    await operacao.getByRole('option', { name: 'Pina', exact: true }).click();
    await expect(operacao.getByRole('row').filter({ hasText: numero })).toContainText('aguardando preparo');
    await expect(operacao.getByText(`Itens do pedido ${numero}`, { exact: true })).toBeVisible();
    await expect(operacao.getByRole('row').filter({ hasText: 'Hambúrguer Clássico' })).toContainText('2');
    await operacao.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
    await expect(operacao.getByText('Preparo iniciado e insumos baixados.')).toBeVisible();
    await page.reload();
    await expect(page.getByText('em preparo', { exact: true })).toBeVisible();
  } finally {
    await operacao.goto('/unidades');
    await retomar(operacao, 'Boa Viagem');
    await operacao.close();
  }
});

test('F4: prefere a unidade da própria região quando duas unidades podem atender', async ({ page }) => {
  await page.goto('/meu-pedido');
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da prioridade');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua de teste, 100, Pina');
  await expect(page.getByRole('textbox', { name: 'Região de entrega' })).toHaveValue('Pina');
  await adicionar(page, /Hambúrguer Clássico · Pina$/, '1');
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByText('Unidade: Pina', { exact: true })).toBeVisible();
  await expect(page.getByText('enviado', { exact: true })).toBeVisible();
});

test('F4: escolhe uma unidade por rascunho e bloqueia a mistura entre abas', async ({ page, context }) => {
  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Boa Viagem');
  await expect(page.getByText('Escolha apenas uma unidade para concluir seu pedido.')).toBeVisible();

  const outraAba = await context.newPage();
  try {
    await outraAba.goto('/meu-pedido');
    await escolherUnidade(outraAba, 'Pina');
    await outraAba.locator('#produto-do-pedido').click();
    await expect(outraAba.getByRole('option')).toHaveText(['Hambúrguer Clássico · Pina']);
    await outraAba.getByRole('option', { name: 'Hambúrguer Clássico · Pina', exact: true }).click();

    await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
    await expect(page.locator('#unidade-do-pedido')).toHaveJSProperty('disabled', true);
    await outraAba.getByRole('button', { name: 'Adicionar', exact: true }).click();
    await expect(outraAba.getByRole('alert')).toHaveText('Escolha apenas uma unidade para concluir seu pedido.');
    await outraAba.reload();
    await expect(outraAba.locator('#unidade-do-pedido')).toHaveJSProperty('disabled', true);
    const linha = outraAba.getByRole('row').filter({ hasText: 'Hambúrguer Clássico' });
    await expect(linha).toHaveCount(1);
    await expect(linha.getByRole('cell').nth(1)).toHaveText('1');

    await linha.getByRole('button', { name: 'Remover', exact: true }).click();
    await expect(outraAba.locator('#unidade-do-pedido')).toHaveJSProperty('disabled', false);
    await escolherUnidade(outraAba, 'Pina');
    await adicionar(outraAba, /Hambúrguer Clássico · Pina$/, '1');
    await outraAba.getByRole('button', { name: 'Enviar pedido' }).click();
    await expect(outraAba.getByText('Unidade: Pina', { exact: true })).toBeVisible();
    await expect(outraAba.getByText('enviado', { exact: true })).toBeVisible();
  } finally {
    await outraAba.close();
  }
});

test('F4: região adicional cadastrada atende sem herdar cobertura de outra unidade', async ({ page, context }) => {
  const administracao = await context.newPage();
  await administracao.goto('/unidades');
  const pina = linhaDaUnidade(administracao, 'Pina');
  const dialogo = administracao.getByRole('dialog');
  await pina.getByRole('button', { name: 'Editar', exact: true }).click();
  const cobertura = await dialogo.getByLabel('Regiões adicionais').inputValue();
  await dialogo.getByLabel('Regiões adicionais').fill(`${cobertura}, Piedade`);
  await dialogo.getByRole('button', { name: 'Salvar' }).click();
  await expect(pina).toContainText('Piedade');
  try {
    await page.goto('/meu-pedido');
    await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente de Piedade');
    await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua de teste, 100, Piedade');
    await expect(page.getByRole('textbox', { name: 'Região de entrega' })).toHaveValue('Piedade');
    await page.locator('#produto-do-pedido').click();
    await expect(page.getByRole('option')).toHaveText(['Hambúrguer Clássico · Pina']);
    await page.getByRole('option', { name: 'Hambúrguer Clássico · Pina', exact: true }).click();
    await page.getByRole('button', { name: 'Adicionar', exact: true }).click();
    await page.getByRole('button', { name: 'Enviar pedido' }).click();
    await expect(page.getByText('Unidade: Pina', { exact: true })).toBeVisible();
  } finally {
    await pina.getByRole('button', { name: 'Editar', exact: true }).click();
    await dialogo.getByLabel('Regiões adicionais').fill(cobertura);
    await dialogo.getByRole('button', { name: 'Salvar' }).click();
    await expect(pina).not.toContainText('Piedade');
    await administracao.close();
  }
});

test('F4: região disponível sem a composição do rascunho gera recusa com motivo', async ({ page }) => {
  await page.goto('/meu-pedido');
  await preencherEntrega(page, 'Boa Viagem');
  await adicionar(page, /Hambúrguer Clássico · Boa Viagem$/, '1');
  await page.getByRole('textbox', { name: 'Região de entrega' }).fill('Centro');
  await expect(page.getByRole('button', { name: 'Adicionar', exact: true })).toBeDisabled();
  await expect(page.getByRole('row').filter({ hasText: 'Hambúrguer Clássico' })).toBeVisible();
  await page.getByRole('button', { name: 'Enviar pedido' }).click();
  await expect(page.getByRole('alert')).toHaveText('nenhuma unidade disponível da região fornece todos os produtos do pedido');
  await expect(page.getByText('recusado', { exact: true })).toBeVisible();
  await expect(page.getByText('Unidade: Não atribuída', { exact: true })).toBeVisible();
});

test('F4: cancelamento preserva histórico e impede uma tentativa de preparo já aberta', async ({ page, browser, baseURL }) => {
  const cozinha = await browser.newPage({ baseURL });
  try {
    const numero = await enviarParaBoaViagem(page);
    const antes = await saldos(cozinha);
    await selecionarPreparo(cozinha, numero);
    await page.getByRole('button', { name: 'Cancelar pedido', exact: true }).click();
    await page.getByRole('button', { name: 'Confirmar cancelamento' }).click();
    await expect(page.getByText('cancelado', { exact: true })).toBeVisible();

    await cozinha.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
    await expect(cozinha.getByText('o preparo só pode ser iniciado com o pedido enviado')).toBeVisible();
    expect(await saldos(cozinha)).toEqual(antes);
    await page.goto('/meus-pedidos');
    await expect(page.getByRole('row').filter({ hasText: numero })).toContainText('cancelado');
  } finally {
    await cozinha.close();
  }
});

test('F4: o preparo iniciado recusa cancelamento e pode ser concluído sem ponto de despacho', async ({ page, browser, baseURL }) => {
  const cozinha = await browser.newPage({ baseURL });
  try {
    const numero = await enviarParaBoaViagem(page);
    await page.getByRole('button', { name: 'Cancelar pedido', exact: true }).click();
    await selecionarPreparo(cozinha, numero);
    await cozinha.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
    await expect(cozinha.getByText('Preparo iniciado e insumos baixados.')).toBeVisible();

    await page.bringToFront();
    await page.getByRole('button', { name: 'Confirmar cancelamento' }).click();
    await expect(page.getByRole('alert')).toHaveText('o cliente só pode cancelar pedido enviado antes do preparo');
    await expect(page.getByText('em preparo', { exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Cancelar pedido', exact: true })).toHaveCount(0);

    await cozinha.bringToFront();
    await cozinha.getByRole('button', { name: 'Concluir preparo' }).click();
    await expect(cozinha.getByText('Preparo concluído.', { exact: true })).toBeVisible();
    await page.reload();
    await expect(page.getByText('concluído', { exact: true })).toBeVisible();
  } finally {
    await cozinha.close();
  }
});

test('F4: saldo insuficiente aparece no histórico e preserva os saldos', async ({ page, browser, baseURL }) => {
  const cozinha = await browser.newPage({ baseURL });
  try {
    const numero = await enviarParaBoaViagem(page, '1000');
    const antes = await saldos(cozinha);
    await selecionarPreparo(cozinha, numero);
    await cozinha.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click();
    await expect(cozinha.getByText(/falta de saldo do insumo/)).toBeVisible();
    expect(await saldos(cozinha)).toEqual(antes);
    await page.goto('/meus-pedidos');
    const linha = page.getByRole('row').filter({ hasText: numero });
    await expect(linha).toContainText('recusado');
    await expect(linha).toContainText('falta de saldo do insumo');
  } finally {
    await cozinha.close();
  }
});

test('F4: cliente e cozinha em sessões diferentes disputam a mesma transição', async ({ page, browser, baseURL }) => {
  const cozinha = await browser.newPage({ baseURL });
  try {
    const numero = await enviarParaBoaViagem(page);
    await selecionarPreparo(cozinha, numero);
    await page.getByRole('button', { name: 'Cancelar pedido', exact: true }).click();
    await Promise.all([
      page.getByRole('button', { name: 'Confirmar cancelamento' }).click(),
      cozinha.getByRole('button', { name: 'Iniciar preparo e dar baixa' }).click(),
    ]);
    await expect(page.getByText(/^(cancelado|em preparo)$/)).toBeVisible();
    const estado = await page.getByText(/^(cancelado|em preparo)$/).innerText();
    if (estado === 'cancelado') {
      await expect(cozinha.getByText('o preparo só pode ser iniciado com o pedido enviado')).toBeVisible();
    } else {
      await expect(cozinha.getByText('Preparo iniciado e insumos baixados.')).toBeVisible();
      await expect(page.getByRole('alert')).toHaveText('o cliente só pode cancelar pedido enviado antes do preparo');
    }
  } finally {
    await cozinha.close();
  }
});
