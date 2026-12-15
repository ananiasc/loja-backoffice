const { expect } = require('@playwright/test');
const { esperarAjax, porId, clicar } = require('./primefaces');

const FORMAS_DE_FECHAR = ['esc', 'x', 'botao', 'esc'];

function linhas(page) {
  return page.locator('[id="lista:tabela_data"] > tr');
}

async function primeiraCelula(page, linha) {
  return (await linhas(page).nth(linha).locator('td').first().innerText()).trim();
}

async function pesquisar(page, texto) {
  await porId(page, 'lista:texto').fill(texto);
  await clicar(page, 'lista:pesquisar');
}

async function abrirModal(page, botao, modal) {
  await clicar(page, botao);
  await expect(porId(page, modal)).toBeVisible();
}

async function fechar(page, modal, forma) {
  if (forma === 'esc') {
    await page.keyboard.press('Escape');
  }
  if (forma === 'x') {
    await porId(page, modal).locator('.ui-dialog-titlebar-close').click();
  }
  if (forma === 'botao') {
    await porId(page, `${modal}Form:fechar`).click();
  }
  await expect(porId(page, modal)).toBeHidden();
}

async function salvar(page, modal) {
  await clicar(page, `${modal}Form:salvar`);
  await expect(porId(page, modal)).toBeHidden();
}

module.exports = { FORMAS_DE_FECHAR, linhas, primeiraCelula, pesquisar, abrirModal, fechar, salvar, esperarAjax };
