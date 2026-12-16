const { test, expect } = require('../helpers/fixtures');
const ambiente = require('../helpers/ambiente');
const cenario = require('../helpers/cenario');
const { entrar, tentarEntrar, sair, cookieDaSessao, MENSAGEM_FALHA, NO_LOGIN } = require('../helpers/login');
const { abrir, porId } = require('../helpers/primefaces');
const { abrirEsperandoErro } = require('../helpers/seguranca');

const CREDENCIAIS = /\/login\.xhtml\?erro=credenciais$/;
const SO_O_LOGIN = /\/login\.xhtml$/;
const NO_INICIO = /\/app\/inicio\.xhtml/;
const FALHAS_POR_LOGIN_E_IP = 5;

test.describe.serial('Login', () => {
  test('entra com a senha certa e sai', async ({ page }) => {
    await entrar(page);
    await expect(page).toHaveURL(NO_INICIO);
    await expect(porId(page, 'usuario')).toBeVisible();

    await sair(page);

    await expect(porId(page, 'aviso')).toContainText('Você saiu do painel.');
    await abrir(page, '/app/usuarios.xhtml');
    await expect(page).toHaveURL(NO_LOGIN);
  });

  test('sem login toda página vai para o login', async ({ page }) => {
    for (const caminho of ['/', '/app/inicio.xhtml', '/app/produtos.xhtml', '/app/usuarios.xhtml',
      '/app/perfis.xhtml', '/app/administracao/usuariosLogados.xhtml', '/app/aparencia.xhtml',
      '/app/alterarSenha.xhtml', '/actuator/info', '/qualquer/coisa.xhtml', '/naoexiste',
      '/template/templatePaginaBackoffice.xhtml', '/fragmentos/usuario/cadastroUsuarioModal.xhtml']) {
      await abrir(page, caminho);
      await expect(page, caminho).toHaveURL(SO_O_LOGIN);
      await expect(porId(page, 'entrar')).toBeVisible();
    }
  });

  test('senha errada, usuário inexistente, inativo e sem perfil ativo recebem a mesma mensagem', async ({ page }) => {
    const inativo = cenario.inativar(cenario.usuario(cenario.perfil('INICIO_VISUALIZAR')));
    const semPerfilAtivo = cenario.usuario(cenario.perfilInativo());
    const tentativas = [
      { login: ambiente.admin.login, senha: 'SenhaErrada1' },
      { login: cenario.unico('e2e.ninguem'), senha: 'SenhaErrada1' },
      { login: inativo.login, senha: cenario.SENHA },
      { login: semPerfilAtivo.login, senha: cenario.SENHA },
    ];

    for (const tentativa of tentativas) {
      await tentarEntrar(page, tentativa);
      await expect(page).toHaveURL(CREDENCIAIS);
      await expect(porId(page, 'erro')).toHaveText(MENSAGEM_FALHA);
    }
    await abrir(page, '/app/inicio.xhtml');
    await expect(page).toHaveURL(NO_LOGIN);
  });

  test('login com o formulário de outra sessão não entra', async ({ page, context }) => {
    await page.goto('/login.xhtml');
    await context.clearCookies();
    await page.locator('#usuario').fill(ambiente.admin.login);
    await page.locator('#senha').fill(ambiente.admin.senha);
    await Promise.all([page.waitForURL(/login\.xhtml\?expirou=1$/), page.locator('#entrar').click()]);

    await expect(porId(page, 'aviso')).toContainText('Sua sessão expirou.');
    await abrir(page, '/app/inicio.xhtml');
    await expect(page).toHaveURL(NO_LOGIN);
  });

  test('cookie da sessão é HttpOnly, SameSite Lax e troca no login', async ({ page, context }) => {
    await abrir(page, '/login.xhtml');
    const antes = cookieDaSessao(await context.cookies());

    await entrar(page);
    const depois = cookieDaSessao(await context.cookies());

    expect(antes).toBeDefined();
    expect(depois.httpOnly).toBe(true);
    expect(depois.sameSite).toBe('Lax');
    expect(depois.value).not.toBe(antes.value);
  });

  test('logout só pelo botão', async ({ page, context }) => {
    await entrar(page);
    const logado = cookieDaSessao(await context.cookies());

    await abrirEsperandoErro(page, '/logout');
    await abrir(page, '/app/inicio.xhtml');
    await expect(page).toHaveURL(NO_INICIO);

    await sair(page);

    expect(cookieDaSessao(await context.cookies()).value).not.toBe(logado.value);
    await abrir(page, '/app/inicio.xhtml');
    await expect(page).toHaveURL(NO_LOGIN);
  });

  test('novo login encerra a sessão anterior', async ({ page, outraPagina }) => {
    const usuario = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR'));
    const credenciais = { login: usuario.login, senha: cenario.SENHA };
    await entrar(page, credenciais);
    await expect(page).toHaveURL(NO_INICIO);

    await entrar(outraPagina, credenciais);
    await abrir(page, '/app/inicio.xhtml');

    await expect(page).toHaveURL(/\/login\.xhtml\?encerrada=1$/);
    await expect(porId(page, 'aviso')).toContainText('Sua sessão foi encerrada.');
    await abrir(outraPagina, '/app/inicio.xhtml');
    await expect(outraPagina).toHaveURL(NO_INICIO);
  });

  test('limita as tentativas por usuário', async ({ page }) => {
    const usuario = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR'));
    for (let tentativa = 0; tentativa < FALHAS_POR_LOGIN_E_IP; tentativa += 1) {
      await tentarEntrar(page, { login: usuario.login, senha: 'SenhaErrada1' });
      await expect(page).toHaveURL(CREDENCIAIS);
    }

    await tentarEntrar(page, { login: usuario.login, senha: cenario.SENHA });

    await expect(page).toHaveURL(CREDENCIAIS);
    await expect(porId(page, 'erro')).toHaveText(MENSAGEM_FALHA);
    await entrar(page);
    await expect(page).toHaveURL(NO_INICIO);
  });
});
