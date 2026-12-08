import { expect, test } from '@playwright/test';

const perfis = [
  {
    entrada: 'Fazer um pedido',
    rota: '/meu-pedido',
    telas: ['Meu pedido', 'Meus pedidos', 'Minha fidelidade'],
  },
  {
    entrada: 'Abrir gestão da unidade',
    rota: '/insumos',
    telas: ['Funcionários', 'Insumos', 'Ficha técnica', 'Cardápio', 'Fornecedores', 'Compras',
      'Entregadores', 'Zonas e taxas', 'Despacho e entregas', 'Recompensas', 'Cupons', 'Pedidos', 'Estações',
      'Preparo dos produtos', 'Painel da cozinha'],
  },
  {
    entrada: 'Abrir fila de preparo',
    rota: '/preparo',
    telas: ['Preparo do pedido', 'Fila de preparo'],
  },
  {
    entrada: 'Abrir minhas entregas',
    rota: '/minhas-entregas',
    telas: ['Minhas entregas'],
  },
  {
    entrada: 'Abrir administração da rede',
    rota: '/unidades',
    telas: ['Unidades', 'Cardápio'],
  },
];

test('a página inicial abre os cinco perfis com os menus correspondentes', async ({ page }) => {
  await page.goto('/');
  const menu = page.getByRole('navigation', { name: 'Telas do perfil' });

  for (const perfil of perfis) {
    await expect(page.getByRole('heading', { name: 'Escolha seu perfil' })).toBeVisible();
    await expect(menu).not.toBeVisible();
    await page.getByRole('link', { name: perfil.entrada, exact: true }).click();
    await expect(page).toHaveURL(url => url.pathname === perfil.rota);
    await expect(menu.getByRole('link')).toHaveText(['Trocar perfil', ...perfil.telas]);
    await expect(menu.locator('[aria-current="page"]')).toHaveJSProperty('pathname', perfil.rota);
    await menu.getByRole('link', { name: 'Trocar perfil' }).click();
  }
});

test('Cardápio mantém o menu de origem e trocar de perfil preserva o rascunho', async ({ page }) => {
  await page.goto('/');
  const menu = page.getByRole('navigation', { name: 'Telas do perfil' });
  await page.getByRole('link', { name: 'Fazer um pedido' }).click();
  await page.getByRole('textbox', { name: 'Nome do cliente' }).fill('Cliente da navegação');
  await page.getByRole('textbox', { name: 'Endereço de entrega' }).fill('Rua dos Navegantes, 100, Boa Viagem');
  await expect(page.getByRole('textbox', { name: 'Região de entrega' })).toHaveValue('Boa Viagem');

  await menu.getByRole('link', { name: 'Trocar perfil' }).click();
  await page.getByRole('link', { name: 'Abrir gestão da unidade' }).click();
  await menu.getByRole('link', { name: 'Cardápio', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Cardápio e preços' })).toBeVisible();
  await page.reload();
  await expect(menu.getByRole('link', { name: 'Funcionários' })).toBeVisible();

  await menu.getByRole('link', { name: 'Trocar perfil' }).click();
  await page.getByRole('link', { name: 'Abrir administração da rede' }).click();
  await menu.getByRole('link', { name: 'Cardápio', exact: true }).click();
  await expect(menu.getByRole('link')).toHaveText(['Trocar perfil', 'Unidades', 'Cardápio']);
  await page.reload();
  await expect(menu.getByRole('link', { name: 'Unidades' })).toBeVisible();

  await menu.getByRole('link', { name: 'Trocar perfil' }).click();
  await page.getByRole('link', { name: 'Fazer um pedido' }).click();
  await expect(page.getByRole('textbox', { name: 'Nome do cliente' })).toHaveValue('Cliente da navegação');
});
