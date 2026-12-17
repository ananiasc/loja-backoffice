const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const { entrar, sair } = require('../helpers/login');
const { abrir, porId } = require('../helpers/primefaces');

const PADRAO = 'aura-light-emerald';
const ESCOLHIDO = 'arya-blue';

function tema(page, nome) {
  return page.locator(`link[href*="primefaces-${nome}"]`);
}

async function escolherTema(page, nome) {
  await porId(page, 'aparencia:tema').click();
  const painel = porId(page, 'aparencia:tema_panel');
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${nome}"]`).click();
  await expect(painel).toBeHidden();
  await Promise.all([
    page.waitForURL(/\/app\/aparencia\.xhtml/),
    porId(page, 'aparencia:aplicar').click(),
  ]);
  await page.waitForLoadState('networkidle');
}

test.describe.serial('Aparência', () => {
  test('tema fica salvo para o usuário e não muda o de outro usuário logado ao mesmo tempo', async ({ page, browser }) => {
    const perfil = cenario.perfil('APARENCIA_ALTERAR');
    const quemEscolhe = cenario.usuario(perfil);
    const outro = cenario.usuario(perfil);
    const antes = cenario.temaDoUsuario(quemEscolhe);
    expect(antes.tema).toBeNull();

    const contexto = await browser.newContext();
    const paginaDoOutro = await contexto.newPage();
    try {
      await entrar(paginaDoOutro, { login: outro.login, senha: cenario.SENHA });
      await expect(tema(paginaDoOutro, PADRAO)).toHaveCount(1);

      await entrar(page, { login: quemEscolhe.login, senha: cenario.SENHA });
      await abrir(page, '/app/aparencia.xhtml');
      await expect(tema(page, PADRAO)).toHaveCount(1);
      await expect(page.getByText('A escolha fica salva para o seu usuário')).toBeVisible();
      await escolherTema(page, ESCOLHIDO);
      await expect(tema(page, ESCOLHIDO)).toHaveCount(1);

      const depois = cenario.temaDoUsuario(quemEscolhe);
      expect(depois.tema).toBe(ESCOLHIDO);
      expect(depois.versao, 'o tema é gravado pela entidade').toBe(antes.versao + 1);
      expect(cenario.auditoriaDoTema(quemEscolhe)).toEqual([{
        revtype: 1,
        login: quemEscolhe.login,
        tema: ESCOLHIDO,
        tema_mod: true,
        nome_mod: false,
        ativo_mod: false,
        perfis_mod: false,
      }]);
      expect(cenario.auditoriaDoTema(outro)).toEqual([]);

      await sair(page);
      await expect(tema(page, PADRAO)).toHaveCount(1);
      await entrar(page, { login: quemEscolhe.login, senha: cenario.SENHA });
      await expect(tema(page, ESCOLHIDO)).toHaveCount(1);
      await abrir(page, '/app/aparencia.xhtml');
      await expect(porId(page, 'aparencia:tema_label')).toHaveText(ESCOLHIDO);

      await paginaDoOutro.reload();
      await expect(tema(paginaDoOutro, PADRAO)).toHaveCount(1);
      expect(cenario.temaDoUsuario(outro).tema).toBeNull();
    } finally {
      await contexto.close();
    }
  });
});
