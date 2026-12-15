const { expect } = require('@playwright/test');

async function esperarAjax(page) {
  await page.waitForFunction(
    () => !window.PrimeFaces || !PrimeFaces.ajax || PrimeFaces.ajax.Queue.isEmpty(),
    null,
    { timeout: 15000 },
  );
}

function porId(page, id) {
  return page.locator(`[id="${id}"]`);
}

async function clicar(page, id) {
  await porId(page, id).click();
  await esperarAjax(page);
}

async function abrir(page, caminho) {
  const resposta = await page.goto(caminho);
  await page.waitForLoadState('networkidle');
  return resposta;
}

function linkDoMenu(page, caminho) {
  return page.locator(`[id="menu"] a[href$="${caminho}"]`);
}

function growl(page) {
  return page.locator('.ui-growl');
}

async function confirmar(page) {
  const dialogo = page.locator('.ui-confirm-dialog');
  await expect(dialogo).toBeVisible();
  await dialogo.locator('.ui-confirmdialog-yes').click();
}

module.exports = { esperarAjax, porId, clicar, abrir, linkDoMenu, growl, confirmar };
