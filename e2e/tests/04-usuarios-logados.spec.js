const { test, expect } = require('../helpers/fixtures');
const ambiente = require('../helpers/ambiente');
const cenario = require('../helpers/cenario');
const { entrar, NO_LOGIN } = require('../helpers/login');
const {
  abrir, porId, clicar, confirmar, esperarAjax, abrirAcoes,
} = require('../helpers/primefaces');
const { linhas } = require('../helpers/dialogos');

test('usuários logados: filtra por nome e login, limpa e encerra as sessões do outro usuário', async ({ page, outraPagina }) => {
  const outro = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR'));
  await entrar(outraPagina, { login: outro.login, senha: cenario.SENHA });
  await entrar(page);
  await abrir(page, '/app/administracao/usuariosLogados.xhtml');

  await porId(page, 'lista:login').fill(outro.login);
  await clicar(page, 'lista:pesquisar');
  await expect(linhas(page)).toHaveCount(1);
  await expect(linhas(page).first()).toContainText(outro.login);

  await clicar(page, 'lista:limpar');
  await expect(porId(page, 'lista:login')).toHaveValue('');
  await expect(porId(page, 'lista:tabela_data')).toContainText(ambiente.admin.login);

  await porId(page, 'lista:nome').fill(outro.nome.toUpperCase());
  await clicar(page, 'lista:pesquisar');
  await expect(linhas(page)).toHaveCount(1);
  await expect(porId(page, 'lista:tabela:0:encerrar')).toHaveCount(1);

  await abrirAcoes(page, 'lista:tabela:0:encerrar');
  await porId(page, 'lista:tabela:0:encerrar').click();
  await confirmar(page);
  await esperarAjax(page);
  await expect(porId(page, 'lista:tabela_data')).not.toContainText(outro.login);

  await abrir(outraPagina, '/app/inicio.xhtml');
  await expect(outraPagina).toHaveURL(NO_LOGIN);
});
