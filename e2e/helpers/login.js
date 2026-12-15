const { expect } = require('@playwright/test');
const ambiente = require('./ambiente');
const { esperarAjax } = require('./primefaces');

const MENSAGEM_FALHA = 'Usuário ou senha inválidos.';
const NO_LOGIN = /\/login\.xhtml/;

async function preencher(page, credenciais) {
  await page.goto('/login.xhtml');
  await page.locator('#usuario').fill(credenciais.login);
  await page.locator('#senha').fill(credenciais.senha);
}

async function entrar(page, credenciais = ambiente.admin) {
  await preencher(page, credenciais);
  await Promise.all([
    page.waitForURL((url) => !url.pathname.endsWith('/login.xhtml')),
    page.locator('#entrar').click(),
  ]);
  await page.waitForLoadState('networkidle');
  await esperarAjax(page);
  await expect(page).not.toHaveURL(NO_LOGIN);
}

async function tentarEntrar(page, credenciais) {
  await preencher(page, credenciais);
  await Promise.all([
    page.waitForURL(/login\.xhtml\?/),
    page.locator('#entrar').click(),
  ]);
  await page.waitForLoadState('networkidle');
}

async function sair(page) {
  await Promise.all([
    page.waitForURL(/login\.xhtml\?saiu=1$/),
    page.locator('#sair button').click(),
  ]);
  await page.waitForLoadState('networkidle');
}

function cookieDaSessao(cookies) {
  return cookies.find((cookie) => cookie.name === 'LOJA_BO_SESSAO');
}

module.exports = { entrar, tentarEntrar, sair, cookieDaSessao, MENSAGEM_FALHA, NO_LOGIN };
