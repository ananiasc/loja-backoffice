const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const { entrar } = require('../helpers/login');
const {
  abrir, porId, clicar, growl, esperarAjax, abrirAcoes,
} = require('../helpers/primefaces');
const {
  linhas, abrirModal, fechar, salvar,
} = require('../helpers/dialogos');

const MODAL = 'cadastroSecaoModal';

async function escolherNoSelect(page, id, rotulo) {
  await porId(page, id).click();
  const painel = porId(page, `${id}_panel`);
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${rotulo}"]`).click();
  await expect(painel).toBeHidden();
}

async function pesquisarSecao(page, titulo, situacao) {
  await porId(page, 'lista:titulo').fill(titulo);
  if (situacao) {
    await escolherNoSelect(page, 'lista:situacao', situacao);
  }
  await clicar(page, 'lista:pesquisar');
}

function aba(page, modal, titulo) {
  return porId(page, modal).locator('.ui-tabs-nav li').filter({ hasText: titulo });
}

function pickList(page) {
  return porId(page, `${MODAL}Form:abas:produtos`);
}

function itens(page, lista) {
  return pickList(page).locator(`.ui-picklist-${lista} li.ui-picklist-item:visible`);
}

async function moverParaASecao(page, nome) {
  await itens(page, 'source').filter({ hasText: nome }).dblclick();
  await expect.poll(() => nomesNaSecao(page)).toContain(nome);
}

async function nomesNaSecao(page) {
  const rotulos = await pickList(page).evaluate((elemento) => {
    const enviados = elemento.querySelector('select[name$="_target"]');
    return [...enviados.options].map((opcao) => elemento
      .querySelector(`li.ui-picklist-item[data-item-value="${opcao.value}"]`).getAttribute('data-item-label'));
  });
  return rotulos.map((rotulo) => rotulo.split('—')[0].trim());
}

test.describe.serial('Seções da página inicial', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page);
  });

  test('inclui seção de produtos, reordena, visualiza, altera, recusa segundo Estilos e exclui', async ({ page }) => {
    const marca = cenario.unico('e2e sec ');
    const categoria = cenario.categoria();
    const [a, b, c] = ['a', 'b', 'c'].map((letra) => cenario.produtoChamado(`${marca} produto ${letra}`, categoria));
    const titulo = `${marca} Vitrine`;
    const slug = `${marca.replace(/ /g, '-')}-vitrine`;
    await abrir(page, '/app/secoes.xhtml');

    await abrirModal(page, 'lista:novo', MODAL);
    await porId(page, `${MODAL}Form:abas:titulo`).fill(titulo);
    await porId(page, `${MODAL}Form:abas:ordem_input`).fill('950');
    await aba(page, MODAL, 'Produtos').click();
    await pickList(page).locator('.ui-picklist-filter').first().pressSequentially(marca);
    await expect(itens(page, 'source')).toHaveCount(3);
    for (const produto of [a, b, c]) {
      await moverParaASecao(page, produto.nome);
    }
    await itens(page, 'target').filter({ hasText: c.nome }).click();
    await expect(itens(page, 'target').filter({ hasText: c.nome })).toHaveClass(/ui-state-highlight/);
    await pickList(page).locator('.ui-picklist-target-controls .ui-picklist-button-move-top').click();
    await expect.poll(() => nomesNaSecao(page)).toEqual([c.nome, a.nome, b.nome]);
    await salvar(page, MODAL);
    await expect(growl(page)).toContainText('Seção incluída');
    expect(cenario.secaoNoBanco(titulo)).toMatchObject({
      slug, tipo: 'PRODUTOS', ordem: 950, ativa: true, incluidaNoBackoffice: true,
      produtos: [c.nome, a.nome, b.nome], ordens: [1, 2, 3],
    });

    await pesquisarSecao(page, marca);
    await expect(linhas(page)).toHaveCount(1);
    const colunas = linhas(page).first().locator('td');
    await expect(colunas.nth(0)).toHaveText('950');
    await expect(colunas.nth(2)).toHaveText(slug);
    await expect(colunas.nth(3)).toHaveText('Produtos');
    await expect(colunas.nth(4)).toHaveText('3');
    await expect(colunas.nth(5)).toHaveText('Ativa');

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarSecaoModal');
    await expect(porId(page, 'visualizarSecaoModalForm:abas:slug')).toHaveText(slug);
    await expect(porId(page, 'visualizarSecaoModalForm:abas:tipo')).toHaveText('Produtos');
    await aba(page, 'visualizarSecaoModal', 'Produtos').click();
    const naVisualizacao = porId(page, 'visualizarSecaoModalForm:abas:produtos_data').locator('tr td:nth-child(2)');
    await expect(naVisualizacao).toHaveText([c.nome, a.nome, b.nome]);
    await fechar(page, 'visualizarSecaoModal', 'esc');

    cenario.inativarProduto(a);
    const novoTitulo = `${marca} Vitrine de inverno`;
    await abrirModal(page, 'lista:tabela:0:alterar', MODAL);
    await expect(porId(page, MODAL)).not.toContainText(slug);
    await expect(porId(page, `${MODAL}Form:abas:tipo`)).toHaveClass(/ui-state-disabled/);
    await porId(page, `${MODAL}Form:abas:titulo`).fill(novoTitulo);
    await porId(page, `${MODAL}Form:abas:ativa`).locator('.ui-chkbox-box').click();
    await aba(page, MODAL, 'Produtos').click();
    await expect.poll(() => nomesNaSecao(page)).toEqual([c.nome, a.nome, b.nome]);
    await expect(itens(page, 'target').filter({ hasText: a.nome })).toContainText('Inativo');
    await expect(itens(page, 'source').filter({ hasText: a.nome })).toHaveCount(0);
    await itens(page, 'target').filter({ hasText: b.nome }).dblclick();
    await expect.poll(() => nomesNaSecao(page)).toEqual([c.nome, a.nome]);
    await salvar(page, MODAL);
    await expect(growl(page)).toContainText('Seção alterada');
    expect(cenario.secaoNoBanco(novoTitulo)).toMatchObject({
      slug, tipo: 'PRODUTOS', ativa: false, produtos: [c.nome, a.nome], ordens: [1, 2],
    });

    await abrirModal(page, 'lista:novo', MODAL);
    await porId(page, `${MODAL}Form:abas:titulo`).fill(`${marca} Estilos`);
    await porId(page, `${MODAL}Form:abas:ordem_input`).fill('951');
    await escolherNoSelect(page, `${MODAL}Form:abas:tipo`, 'Estilos');
    await esperarAjax(page);
    await expect(aba(page, MODAL, 'Produtos')).toHaveCount(0);
    await expect(porId(page, `${MODAL}Form:abas:titulo`)).toHaveValue(`${marca} Estilos`);
    await clicar(page, `${MODAL}Form:salvar`);
    await expect(porId(page, MODAL)).toContainText('Já existe uma seção do tipo Estilos.');
    await fechar(page, MODAL, 'botao');
    expect(cenario.secaoNoBanco(`${marca} Estilos`)).toBeNull();

    await pesquisarSecao(page, marca, 'Inativas');
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText(novoTitulo);
    await abrirAcoes(page, 'lista:tabela:0:excluir');
    await porId(page, 'lista:tabela:0:excluir').click();
    const confirmacao = page.locator('.ui-confirm-dialog');
    await expect(confirmacao).toContainText('2 produtos serão retirados dela; os produtos não são apagados.');
    await confirmacao.locator('.ui-confirmdialog-yes').click();
    await esperarAjax(page);
    await expect(growl(page)).toContainText('Seção excluída');
    expect(cenario.secaoNoBanco(novoTitulo)).toBeNull();
    expect(cenario.produtoNoBanco(a.nome)).not.toBeNull();
    expect(cenario.produtoNoBanco(c.nome)).not.toBeNull();
    expect(cenario.secoesDosProdutos(a, b, c)).toBe(0);
  });
});
