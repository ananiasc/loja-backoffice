const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const { entrar } = require('../helpers/login');
const {
  abrir, porId, clicar, growl, esperarAjax, confirmar, abrirAcoes,
} = require('../helpers/primefaces');
const {
  linhas, abrirModal, fechar, salvar,
} = require('../helpers/dialogos');

async function escolherNoSelect(page, id, rotulo) {
  await porId(page, id).click();
  const painel = porId(page, `${id}_panel`);
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${rotulo}"]`).click();
  await expect(painel).toBeHidden();
}

async function pesquisarCategoria(page, nome, situacao) {
  await porId(page, 'lista:nome').fill(nome);
  if (situacao) {
    await escolherNoSelect(page, 'lista:situacao', situacao);
  }
  await clicar(page, 'lista:pesquisar');
}

async function excluirPrimeira(page) {
  await abrirAcoes(page, 'lista:tabela:0:excluir');
  await porId(page, 'lista:tabela:0:excluir').click();
  await confirmar(page);
  await esperarAjax(page);
}

test.describe.serial('Categorias', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page);
  });

  test('inclui, visualiza, altera, inativa e exclui categoria sem produtos', async ({ page }) => {
    const marca = cenario.unico('e2e cat ');
    const nome = `${marca} Verão`;
    const slug = `${marca.replace(/ /g, '-')}-verao`;
    await abrir(page, '/app/categorias.xhtml');

    await abrirModal(page, 'lista:novo', 'cadastroCategoriaModal');
    await porId(page, 'cadastroCategoriaModalForm:nome').fill(nome);
    await salvar(page, 'cadastroCategoriaModal');
    await expect(growl(page)).toContainText('Categoria incluída');
    expect(cenario.categoriaNoBanco(nome)).toEqual({ slug, ativo: true });

    await pesquisarCategoria(page, marca);
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(slug);
    await expect(linhas(page).first()).toContainText('Ativa');

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarCategoriaModal');
    await expect(porId(page, 'visualizarCategoriaModalForm:slug')).toHaveText(slug);
    await expect(porId(page, 'visualizarCategoriaModalForm:situacao')).toHaveText('Ativa');
    await expect(porId(page, 'visualizarCategoriaModalForm:quantidadeDeProdutos')).toHaveText('0');
    await fechar(page, 'visualizarCategoriaModal', 'esc');

    await abrirModal(page, 'lista:novo', 'cadastroCategoriaModal');
    await porId(page, 'cadastroCategoriaModalForm:nome').fill(nome.toUpperCase());
    await clicar(page, 'cadastroCategoriaModalForm:salvar');
    await expect(porId(page, 'cadastroCategoriaModal')).toContainText('Já existe uma categoria com este nome.');
    await fechar(page, 'cadastroCategoriaModal', 'botao');

    const novoNome = `${marca} Inverno`;
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroCategoriaModal');
    await expect(porId(page, 'cadastroCategoriaModal')).not.toContainText(slug);
    await porId(page, 'cadastroCategoriaModalForm:nome').fill(novoNome);
    await porId(page, 'cadastroCategoriaModalForm:ativo').locator('.ui-chkbox-box').click();
    await salvar(page, 'cadastroCategoriaModal');
    await expect(growl(page)).toContainText('Categoria alterada');
    expect(cenario.categoriaNoBanco(novoNome)).toEqual({ slug, ativo: false });

    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page).filter({ hasText: marca })).toHaveCount(0);
    await pesquisarCategoria(page, marca, 'Inativas');
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(novoNome);
    await expect(linhas(page).first()).toContainText('Inativa');

    await excluirPrimeira(page);
    await expect(growl(page)).toContainText('Categoria excluída');
    expect(cenario.categoriaNoBanco(novoNome)).toBeNull();
  });

  test('categoria com produto não é excluída e a inativa some do select do produto', async ({ page }) => {
    const comProduto = cenario.categoria();
    cenario.produtoChamado(cenario.unico('e2e na categoria '), comProduto);
    const inativa = cenario.categoria();
    cenario.inativarCategoria(inativa);

    await abrir(page, '/app/categorias.xhtml');
    await pesquisarCategoria(page, comProduto.nome, 'Todas');
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first().locator('td').nth(2)).toHaveText('1');
    await excluirPrimeira(page);
    await expect(growl(page)).toContainText('Há produtos nesta categoria. Mova-os ou inative a categoria.');
    expect(cenario.categoriaNoBanco(comProduto.nome)).not.toBeNull();

    await abrir(page, '/app/produtos.xhtml');
    const filtro = porId(page, 'lista:categoria_panel');
    await porId(page, 'lista:categoria').click();
    await expect(filtro).toBeVisible();
    await filtro.locator(`li[data-label="${inativa.nome}"]`).click();
    await expect(filtro).toBeHidden();

    await abrirModal(page, 'lista:novo', 'cadastroProdutoModal');
    const select = porId(page, 'cadastroProdutoModalForm:abas:categoria_panel');
    await porId(page, 'cadastroProdutoModalForm:abas:categoria').click();
    await expect(select).toBeVisible();
    await expect(select.locator(`li[data-label="${comProduto.nome}"]`)).toHaveCount(1);
    await expect(select.locator(`li[data-label="${inativa.nome}"]`)).toHaveCount(0);
    await select.locator(`li[data-label="${comProduto.nome}"]`).click();
    await expect(select).toBeHidden();
    await fechar(page, 'cadastroProdutoModal', 'botao');
  });
});
