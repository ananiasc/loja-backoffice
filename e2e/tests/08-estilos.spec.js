const path = require('path');
const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const armazenamento = require('../helpers/armazenamento');
const { entrar } = require('../helpers/login');
const {
  abrir, porId, clicar, growl, esperarAjax, confirmar, abrirAcoes,
} = require('../helpers/primefaces');
const {
  linhas, abrirModal, fechar, salvar,
} = require('../helpers/dialogos');

const IMAGEM = path.join(__dirname, '..', 'fixtures', 'imagem-e2e.png');
const MODAL = 'cadastroEstiloModal';

async function escolherNoSelect(page, id, rotulo) {
  await porId(page, id).click();
  const painel = porId(page, `${id}_panel`);
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${rotulo}"]`).click();
  await expect(painel).toBeHidden();
}

async function pesquisarEstilo(page, nome, situacao) {
  await porId(page, 'lista:nome').fill(nome);
  if (situacao) {
    await escolherNoSelect(page, 'lista:situacao', situacao);
  }
  await clicar(page, 'lista:pesquisar');
}

async function abrirAba(page, modal, titulo) {
  await porId(page, modal).locator('.ui-tabs-nav li', { hasText: titulo }).click();
  await expect(porId(page, modal).locator('.ui-tabs-nav li.ui-state-active')).toHaveText(titulo);
}

async function anexarImagem(page) {
  await abrirAba(page, MODAL, 'Imagem');
  await porId(page, `${MODAL}Form:abas:imagem_input`).setInputFiles(IMAGEM);
  await esperarAjax(page);
  await expect(porId(page, `${MODAL}Form:abas:imagemNova`)).toBeVisible();
}

function larguraCarregada(imagem) {
  return imagem.evaluate((elemento) => elemento.complete && elemento.naturalWidth);
}

async function imagemCarregada(imagem) {
  await expect(imagem).toBeVisible();
  await expect.poll(() => larguraCarregada(imagem)).toBe(16);
}

test.describe.serial('Estilos', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page);
  });

  test('inclui com imagem, visualiza, troca a imagem, inativa e exclui; o bucket acompanha', async ({ page }) => {
    const marca = cenario.unico('e2e est ');
    const nome = `${marca} Praia`;
    const slug = `${marca.replace(/ /g, '-')}-praia`;
    const doEstilo = async () => (await armazenamento.imagensDeTeste()).filter((arquivo) => arquivo.startsWith(`${slug}-`));
    await abrir(page, '/app/estilos.xhtml');

    await abrirModal(page, 'lista:novo', MODAL);
    await porId(page, `${MODAL}Form:abas:nome`).fill(nome);
    await porId(page, `${MODAL}Form:abas:ordem_input`).fill('960');
    await anexarImagem(page);
    expect(await doEstilo(), 'nada vai ao bucket antes de salvar').toEqual([]);
    await salvar(page, MODAL);
    await expect(growl(page)).toContainText('Estilo incluído');
    const incluido = cenario.estiloNoBanco(nome);
    expect(incluido).toMatchObject({ slug, ordem: 960, ativo: true, incluidoNoBackoffice: true });
    expect(incluido.imagem).toMatch(new RegExp(`^${slug}-[a-z0-9]{8}\\.png$`));
    expect(await doEstilo()).toEqual([incluido.imagem]);

    await pesquisarEstilo(page, marca);
    await expect(linhas(page)).toHaveCount(1);
    const colunas = linhas(page).first().locator('td');
    await expect(colunas.nth(0)).toHaveText('960');
    await expect(colunas.nth(2)).toHaveText(slug);
    await imagemCarregada(colunas.nth(3).locator('img'));
    await expect(colunas.nth(4)).toHaveText('Ativo');

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarEstiloModal');
    await expect(porId(page, 'visualizarEstiloModalForm:abas:slug')).toHaveText(slug);
    await expect(porId(page, 'visualizarEstiloModalForm:abas:ordem')).toHaveText('960');
    await abrirAba(page, 'visualizarEstiloModal', 'Imagem');
    await imagemCarregada(porId(page, 'visualizarEstiloModalForm:abas:imagem'));
    await expect(porId(page, 'visualizarEstiloModalForm:abas:nomeDaImagem')).toHaveText(incluido.imagem);
    await expect(porId(page, 'visualizarEstiloModal')).not.toContainText('http');
    await fechar(page, 'visualizarEstiloModal', 'esc');

    await abrirModal(page, 'lista:novo', MODAL);
    await porId(page, `${MODAL}Form:abas:nome`).fill(nome.toUpperCase());
    await porId(page, `${MODAL}Form:abas:ordem_input`).fill('961');
    await clicar(page, `${MODAL}Form:salvar`);
    await expect(porId(page, MODAL)).toContainText('Já existe um estilo com este nome.');
    await fechar(page, MODAL, 'botao');

    const novoNome = `${marca} Praia e sol`;
    await abrirModal(page, 'lista:tabela:0:alterar', MODAL);
    await expect(porId(page, `${MODAL}Form:abas:abaDados`)).not.toContainText(slug);
    await porId(page, `${MODAL}Form:abas:nome`).fill(novoNome);
    await porId(page, `${MODAL}Form:abas:ativo`).locator('.ui-chkbox-box').click();
    await abrirAba(page, MODAL, 'Imagem');
    await imagemCarregada(porId(page, `${MODAL}Form:abas:previa`));
    await expect(porId(page, `${MODAL}Form:abas:nomeDaImagem`)).toHaveText(incluido.imagem);
    await anexarImagem(page);
    await salvar(page, MODAL);
    await expect(growl(page)).toContainText('Estilo alterado');
    const alterado = cenario.estiloNoBanco(novoNome);
    expect(alterado).toMatchObject({ slug, ativo: false });
    expect(alterado.imagem).not.toBe(incluido.imagem);
    expect(alterado.imagem).toMatch(new RegExp(`^${slug}-[a-z0-9]{8}\\.png$`));
    expect(await doEstilo(), 'a antiga sai do bucket depois do commit').toEqual([alterado.imagem]);

    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page).filter({ hasText: marca })).toHaveCount(0);
    await pesquisarEstilo(page, marca, 'Inativos');
    await expect(linhas(page)).toHaveCount(1);
    await expect(linhas(page).first()).toContainText('Inativo');

    await abrirAcoes(page, 'lista:tabela:0:excluir');
    await porId(page, 'lista:tabela:0:excluir').click();
    await confirmar(page);
    await esperarAjax(page);
    await expect(growl(page)).toContainText('Estilo excluído');
    expect(cenario.estiloNoBanco(novoNome)).toBeNull();
    expect(await doEstilo(), 'a exclusão apaga a imagem').toEqual([]);
  });

  test('estilo sem imagem aparece com traço e os estilos da carga ficam intactos', async ({ page }) => {
    const nome = `${cenario.unico('e2e est ')} Sem imagem`;
    await abrir(page, '/app/estilos.xhtml');
    await abrirModal(page, 'lista:novo', MODAL);
    await porId(page, `${MODAL}Form:abas:nome`).fill(nome);
    await porId(page, `${MODAL}Form:abas:ordem_input`).fill('962');
    await salvar(page, MODAL);
    await expect(growl(page)).toContainText('Estilo incluído');
    expect(cenario.estiloNoBanco(nome)).toMatchObject({ imagem: '', ativo: true });

    await pesquisarEstilo(page, nome);
    await expect(linhas(page).first().locator('td').nth(3)).toHaveText('—');

    await pesquisarEstilo(page, '');
    for (const estilo of ['Casual', 'Social', 'Festa', 'Academia']) {
      const linha = linhas(page).filter({ has: page.locator('td:nth-child(2)', { hasText: new RegExp(`^${estilo}$`) }) });
      await expect(linha).toHaveCount(1);
      const miniatura = linha.locator('td').nth(3).locator('img');
      await expect(miniatura).toBeVisible();
      await expect.poll(() => larguraCarregada(miniatura)).toBeGreaterThan(0);
    }
  });
});
