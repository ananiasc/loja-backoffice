const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const { entrar, sair } = require('../helpers/login');
const { abrir, porId, clicar, clicarNaAcao, linkDoMenu, abrirAcoes, growl, confirmar } = require('../helpers/primefaces');
const { ACESSO_NEGADO } = require('../helpers/seguranca');
const { linhas, abrirModal, fechar } = require('../helpers/dialogos');

async function escolherSituacao(page, rotulo) {
  await porId(page, 'lista:situacao').click();
  await page.locator('[id="lista:situacao_items"] li', { hasText: new RegExp(`^${rotulo}$`) }).click();
}

async function pesquisarCliente(page, { nome = '', email = '', situacao = 'Todos' }) {
  await porId(page, 'lista:nome').fill(nome);
  await porId(page, 'lista:email').fill(email);
  await escolherSituacao(page, situacao);
  await clicar(page, 'lista:pesquisar');
}

async function entrarComo(page, ...codigos) {
  const usuario = cenario.usuario(cenario.perfil(...codigos));
  await entrar(page, { login: usuario.login, senha: cenario.SENHA });
}

test.describe.serial('Clientes', () => {
  test('filtra por nome e por e-mail, visualiza sem senha e não tem ação de escrita', async ({ page }) => {
    const marca = cenario.unico('e2e cli ');
    const ana = cenario.cliente(`${marca} Ana Souza`);
    const bruno = cenario.cliente(`${marca} Bruno Lima`);
    await entrar(page);
    await abrir(page, '/app/clientes.xhtml');

    await expect(porId(page, 'lista:novo')).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Cadastrar' })).toHaveCount(0);

    await pesquisarCliente(page, { nome: marca });
    await expect(linhas(page)).toHaveCount(2);
    await expect(linhas(page).nth(0)).toContainText(ana.nome);
    await expect(linhas(page).nth(1)).toContainText(bruno.nome);

    await pesquisarCliente(page, { nome: `${marca} BRUNO` });
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(bruno.email);

    await pesquisarCliente(page, { email: ana.email.toUpperCase() });
    await expect(linhas(page)).toHaveCount(1);
    const colunas = linhas(page).first().locator('td');
    await expect(colunas.nth(0)).toHaveText(ana.nome);
    await expect(colunas.nth(1)).toHaveText(ana.email);
    await expect(colunas.nth(2)).toHaveText('15/12/2026 10:30');

    await abrirAcoes(page, 'lista:tabela:0:visualizar');
    const acoes = porId(page, 'lista:tabela:0:acoes_menu').locator('.ui-menuitem');
    await expect(acoes).toHaveText(['Visualizar', 'Bloquear']);
    await page.keyboard.press('Escape');

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarClienteModal');
    const modal = porId(page, 'visualizarClienteModal');
    await expect(porId(page, 'visualizarClienteModalForm:nome')).toHaveText(ana.nome);
    await expect(porId(page, 'visualizarClienteModalForm:email')).toHaveText(ana.email);
    await expect(porId(page, 'visualizarClienteModalForm:cadastradoEm')).toHaveText('15/12/2026 10:30');
    await expect(modal).not.toContainText(/senha/i);
    await expect(modal.locator('input:not([type=hidden]), textarea')).toHaveCount(0);
    await expect(porId(page, 'visualizarClienteModalForm:salvar')).toHaveCount(0);
    await fechar(page, 'visualizarClienteModal', 'botao');

    expect(await page.content()).not.toContain(cenario.HASH_DO_CLIENTE_E2E);
    expect(cenario.clientesDeTeste()).toBeGreaterThanOrEqual(2);
  });

  test('bloqueia com motivo, mostra no visualizar, filtra por situação e desbloqueia', async ({ page }) => {
    const marca = cenario.unico('e2e blq ');
    const dora = cenario.cliente(`${marca} Dora`);
    const eva = cenario.cliente(`${marca} Eva`);
    const antes = cenario.bloqueioDoCliente(dora);
    const operador = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR', 'CLIENTE_VISUALIZAR', 'CLIENTE_BLOQUEAR'));
    await entrar(page, { login: operador.login, senha: cenario.SENHA });
    await abrir(page, '/app/clientes.xhtml');

    await pesquisarCliente(page, { nome: marca });
    await expect(linhas(page)).toHaveCount(2);
    await expect(linhas(page).nth(0).locator('.ui-tag')).toHaveText('Ativo');

    await abrirModal(page, 'lista:tabela:0:bloquear', 'bloqueioClienteModal');
    await expect(porId(page, 'bloqueioClienteModalForm:nomeDoCliente')).toHaveText(dora.nome);
    await porId(page, 'bloqueioClienteModalForm:motivo').fill('Cancelado ');
    await fechar(page, 'bloqueioClienteModal', 'botao');
    expect(cenario.bloqueioDoCliente(dora).ativo).toBe(true);

    await abrirModal(page, 'lista:tabela:0:bloquear', 'bloqueioClienteModal');
    await expect(porId(page, 'bloqueioClienteModalForm:motivo')).toHaveValue('');
    await porId(page, 'bloqueioClienteModalForm:motivo').fill('  Chargeback | cartão contestado  ');
    await clicar(page, 'bloqueioClienteModalForm:bloquear');
    await expect(porId(page, 'bloqueioClienteModal')).toBeHidden();
    await expect(growl(page)).toContainText('Cliente bloqueado.');

    const bloqueado = cenario.bloqueioDoCliente(dora);
    expect(bloqueado).toMatchObject({ ativo: false, motivo: 'Chargeback | cartão contestado', datado: true,
      operador: operador.login });
    expect([bloqueado.nome, bloqueado.email, bloqueado.senhaHash]).toEqual([antes.nome, antes.email, antes.senhaHash]);
    expect(cenario.bloqueioDoCliente(eva).ativo).toBe(true);
    expect(cenario.auditoriaDoCliente(dora)).toEqual([{
      revtype: 1,
      login: operador.login,
      nome: dora.nome,
      email: antes.email,
      ativo: false,
      motivo: 'Chargeback | cartão contestado',
      nome_mod: false,
      email_mod: false,
      ativo_mod: true,
      motivo_bloqueio_mod: true,
    }]);

    await expect(linhas(page).nth(0).locator('.ui-tag')).toHaveText('Bloqueado');
    await abrirAcoes(page, 'lista:tabela:0:visualizar');
    await expect(porId(page, 'lista:tabela:0:acoes_menu').locator('.ui-menuitem')).toHaveText(['Visualizar', 'Desbloquear']);
    await expect(porId(page, 'lista:tabela:0:desbloquear').locator('xpath=ancestor-or-self::*[contains(@class,"ui-button-danger")]')).toHaveCount(0);
    await page.keyboard.press('Escape');
    await expect(porId(page, 'lista:tabela:1:bloquear')).toHaveClass(/ui-button-danger/);

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarClienteModal');
    await expect(porId(page, 'visualizarClienteModalForm:situacao')).toHaveText('Bloqueado');
    await expect(porId(page, 'visualizarClienteModalForm:motivo')).toHaveText('Chargeback | cartão contestado');
    await expect(porId(page, 'visualizarClienteModalForm:bloqueadoEm')).toHaveText(/^\d{2}\/\d{2}\/\d{4} \d{2}:\d{2}$/);
    await expect(porId(page, 'visualizarClienteModalForm:bloqueadoPor')).toHaveText(operador.nome);
    await fechar(page, 'visualizarClienteModal', 'botao');

    await pesquisarCliente(page, { nome: marca, situacao: 'Bloqueados' });
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(dora.nome);
    await pesquisarCliente(page, { nome: marca, situacao: 'Ativos' });
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(eva.nome);

    await pesquisarCliente(page, { nome: marca, situacao: 'Bloqueados' });
    await clicarNaAcao(page, 'lista:tabela:0:desbloquear');
    await expect(page.locator('.ui-confirm-dialog')).toContainText(dora.nome);
    await confirmar(page);
    await expect(growl(page)).toContainText('Cliente desbloqueado.');
    await expect(linhas(page).first()).toHaveText(/Nenhum cliente encontrado/);
    expect(cenario.bloqueioDoCliente(dora)).toMatchObject({ ativo: true, motivo: null, datado: false, operador: null });

    await pesquisarCliente(page, { nome: marca });
    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarClienteModal');
    await expect(porId(page, 'visualizarClienteModalForm:situacao')).toHaveText('Ativo');
    await expect(porId(page, 'visualizarClienteModalForm:motivo')).toHaveCount(0);
  });

  test('a consulta de clientes exige a permissão própria', async ({ page }) => {
    const cliente = cenario.cliente(`${cenario.unico('e2e cli ')} Carla`);
    const bloqueado = cenario.cliente(`${cenario.unico('e2e cli ')} Fabio`);
    cenario.bloquearCliente(bloqueado);

    await entrarComo(page, 'INICIO_VISUALIZAR', 'USUARIO_VISUALIZAR');
    await expect(linkDoMenu(page, '/app/clientes.xhtml')).toHaveCount(0);
    await abrir(page, '/app/clientes.xhtml');
    await expect(page).toHaveURL(ACESSO_NEGADO);

    await abrir(page, '/app/inicio.xhtml');
    await sair(page);
    await entrarComo(page, 'CLIENTE_VISUALIZAR');
    await expect(page).toHaveURL(/\/app\/clientes\.xhtml$/);
    await expect(linkDoMenu(page, '/app/clientes.xhtml')).toHaveCount(1);
    await pesquisarCliente(page, { email: cliente.email });
    await expect(linhas(page)).toHaveCount(1);
    await abrirAcoes(page, 'lista:tabela:0:visualizar');
    await expect(porId(page, 'lista:tabela:0:acoes_menu').locator('.ui-menuitem')).toHaveText(['Visualizar']);
    await page.keyboard.press('Escape');

    await pesquisarCliente(page, { email: bloqueado.email });
    await expect(linhas(page).first().locator('.ui-tag')).toHaveText('Bloqueado');
    await abrirAcoes(page, 'lista:tabela:0:visualizar');
    await expect(porId(page, 'lista:tabela:0:acoes_menu').locator('.ui-menuitem')).toHaveText(['Visualizar']);
  });
});
