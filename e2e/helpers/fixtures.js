const base = require('@playwright/test');
const { vigiar } = require('./seguranca');

const test = base.test.extend({
  problemasDaPagina: [async ({ page }, use) => {
    const problemas = await vigiar(page);
    await use(problemas);
    base.expect(problemas, 'CSP, erro de JS, erro no console ou HTTP 5xx na página').toEqual([]);
  }, { auto: true }],

  outraPagina: async ({ browser }, use) => {
    const contexto = await browser.newContext();
    const pagina = await contexto.newPage();
    const problemas = await vigiar(pagina);
    await use(pagina);
    await contexto.close();
    base.expect(problemas, 'CSP, erro de JS, erro no console ou HTTP 5xx na outra página').toEqual([]);
  },
});

module.exports = { test, expect: base.expect };
