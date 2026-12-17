const { test, expect } = require('../helpers/fixtures');
const ambiente = require('../helpers/ambiente');
const cenario = require('../helpers/cenario');
const { entrar } = require('../helpers/login');
const { abrir, porId, clicar, growl } = require('../helpers/primefaces');
const { linhas, abrirModal, salvar } = require('../helpers/dialogos');

const INCLUSAO = 0;
const ALTERACAO = 1;

async function escolherNoSelect(page, id, rotulo) {
  await porId(page, id).click();
  const painel = porId(page, `${id}_panel`);
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${rotulo}"]`).click();
  await expect(painel).toBeHidden();
}

test.describe.serial('Auditoria', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page);
  });

  test('incluir e alterar gravam a revisão com o login e marcam só o que mudou', async ({ page }) => {
    const marca = cenario.unico('e2e aud ');
    const categoria = `${marca} categoria`;
    const produto = `${marca} produto`;

    await abrir(page, '/app/categorias.xhtml');
    await abrirModal(page, 'lista:novo', 'cadastroCategoriaModal');
    await porId(page, 'cadastroCategoriaModalForm:nome').fill(categoria);
    await salvar(page, 'cadastroCategoriaModal');
    await expect(growl(page)).toContainText('Categoria incluída');
    const [categoriaIncluida] = cenario.auditoriaDaCategoria(categoria);
    expect(categoriaIncluida).toMatchObject({
      revtype: INCLUSAO, login: ambiente.admin.login, nome: categoria, nome_mod: true, slug_mod: true, ativo_mod: true,
    });

    await abrir(page, '/app/produtos.xhtml');
    await abrirModal(page, 'lista:novo', 'cadastroProdutoModal');
    await porId(page, 'cadastroProdutoModalForm:abas:nome').fill(produto);
    await porId(page, 'cadastroProdutoModalForm:abas:descricao').fill('Incluído pelo e2e de auditoria');
    await escolherNoSelect(page, 'cadastroProdutoModalForm:abas:categoria', categoria);
    await porId(page, 'cadastroProdutoModalForm:abas:preco_input').fill('25');
    await porId(page, 'cadastroProdutoModalForm:abas:estoque_input').fill('3');
    await salvar(page, 'cadastroProdutoModal');
    await expect(growl(page)).toContainText('Produto incluído');

    await porId(page, 'lista:nome').fill(produto);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(1);
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroProdutoModal');
    await porId(page, 'cadastroProdutoModalForm:abas:preco_input').fill('31');
    await salvar(page, 'cadastroProdutoModal');
    await expect(growl(page)).toContainText('Produto alterado');
    expect(cenario.produtoNoBanco(produto).preco).toBe(31);

    const [inclusao, alteracao, ...outras] = cenario.auditoriaDoProduto(produto);
    expect(outras).toEqual([]);
    expect(inclusao).toMatchObject({
      revtype: INCLUSAO, login: ambiente.admin.login, preco: 25, nome_mod: true, preco_mod: true, categoria_mod: true,
    });
    expect(alteracao.rev).toBeGreaterThan(inclusao.rev);
    expect(alteracao).toMatchObject({
      revtype: ALTERACAO,
      login: ambiente.admin.login,
      preco: 31,
      preco_mod: true,
      nome_mod: false,
      descricao_mod: false,
      preco_original_mod: false,
      estoque_mod: false,
      imagem_url_mod: false,
      ativo_mod: false,
      categoria_mod: false,
      nota_mod: false,
      data_inclusao_mod: false,
      usuario_inclusao_mod: false,
      data_alteracao_mod: true,
    });
  });
});
