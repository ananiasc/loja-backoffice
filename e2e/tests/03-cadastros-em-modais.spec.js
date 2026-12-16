const { test, expect } = require('../helpers/fixtures');
const path = require('path');
const cenario = require('../helpers/cenario');
const armazenamento = require('../helpers/armazenamento');
const { entrar, sair } = require('../helpers/login');
const {
  abrir, porId, clicar, growl, esperarAjax, confirmar, abrirAcoes,
} = require('../helpers/primefaces');
const { ACESSO_NEGADO } = require('../helpers/seguranca');
const {
  FORMAS_DE_FECHAR, linhas, pesquisar, abrirModal, fechar, salvar,
} = require('../helpers/dialogos');

const LINHAS_DA_REABERTURA = [0, 1, 0, 1];
const IMAGEM = path.join(__dirname, '..', 'fixtures', 'imagem-e2e.png');
const TEXTO_COM_EXTENSAO_DE_IMAGEM = path.join(__dirname, '..', 'fixtures', 'texto-com-extensao-avif.avif');
const ACOES_RECUSADAS = ['alterar', 'visualizar', 'excluir'];

async function validacaoFicaDentroDoModal(page, modal, campo) {
  await abrirModal(page, 'lista:novo', modal);
  await porId(page, `${modal}Form:${campo}`).fill('');
  await clicar(page, `${modal}Form:salvar`);
  await expect(porId(page, modal)).toBeVisible();
  await expect(porId(page, modal).locator('.ui-message-error').first()).toBeVisible();
  await fechar(page, modal, 'esc');
}

async function reabreComOutroRegistro(page, { modal, campo, registros }) {
  let botao = 'alterar';
  if (!campo) {
    botao = 'visualizar';
  }
  for (let vez = 0; vez < LINHAS_DA_REABERTURA.length; vez += 1) {
    const linha = LINHAS_DA_REABERTURA[vez];
    await abrirModal(page, `lista:tabela:${linha}:${botao}`, modal);
    if (campo) {
      await expect(porId(page, `${modal}Form:${campo}`)).toHaveValue(registros[linha]);
    } else {
      await expect(porId(page, modal)).toContainText(registros[linha]);
    }
    await expect(porId(page, modal).locator('.ui-message-error')).toHaveCount(0);
    await expect(porId(page, modal).locator('.ui-messages-error').filter({ visible: true })).toHaveCount(0);
    await fechar(page, modal, FORMAS_DE_FECHAR[vez]);
  }
}

async function escolherPerfil(page, perfil) {
  await porId(page, 'cadastroUsuarioModalForm:perfis').click();
  const painel = porId(page, 'cadastroUsuarioModalForm:perfis_panel');
  await expect(painel).toBeVisible();
  await painel.locator('li', { hasText: perfil.nome }).locator('.ui-chkbox-box').click();
  await painel.locator('.ui-selectcheckboxmenu-close').click();
  await expect(painel).toBeHidden();
}

async function escolherNoSelect(page, id, rotulo) {
  await porId(page, id).click();
  const painel = porId(page, `${id}_panel`);
  await expect(painel).toBeVisible();
  await painel.locator(`li[data-label="${rotulo}"]`).click();
  await expect(painel).toBeHidden();
}

async function abrirAba(page, modal, titulo) {
  await porId(page, modal).locator('.ui-tabs-nav li', { hasText: titulo }).click();
  await expect(porId(page, modal).locator('.ui-tabs-nav li.ui-state-active')).toHaveText(titulo);
}

async function anexar(page, arquivo) {
  await porId(page, 'cadastroProdutoModalForm:abas:imagem_input').setInputFiles(arquivo);
  await esperarAjax(page);
}

async function imagemCarregada(imagem) {
  await expect(imagem).toBeVisible();
  await expect.poll(() => imagem.evaluate((elemento) => elemento.complete && elemento.naturalWidth)).toBe(16);
}

async function trocarDeUsuario(page, usuario) {
  await sair(page);
  await entrar(page, { login: usuario.login, senha: cenario.SENHA });
}

async function acionarRecusado(page, acao) {
  await Promise.all([
    page.waitForURL(ACESSO_NEGADO),
    (async () => {
      await abrirAcoes(page, `lista:tabela:0:${acao}`);
      await porId(page, `lista:tabela:0:${acao}`).click();
      if (acao === 'excluir') {
        await page.locator('.ui-confirm-dialog .ui-confirmdialog-yes').click();
      }
    })(),
  ]);
}

test.describe.serial('Cadastros em modais', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page);
  });

  test('usuários', async ({ page }) => {
    const marca = cenario.unico('e2e.nav');
    const perfil = cenario.perfil('INICIO_VISUALIZAR');
    cenario.usuarioChamado(`${marca}a`, perfil);
    cenario.usuarioChamado(`${marca}b`, perfil);
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, marca);
    await expect(linhas(page)).toHaveCount(2);
    const registros = [`${marca}a`, `${marca}b`];

    await validacaoFicaDentroDoModal(page, 'cadastroUsuarioModal', 'login');
    await reabreComOutroRegistro(page, { modal: 'cadastroUsuarioModal', campo: 'login', registros });
    await reabreComOutroRegistro(page, { modal: 'visualizarUsuarioModal', registros });

    const novoNome = `Nome ${marca}a alterado`;
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroUsuarioModal');
    await porId(page, 'cadastroUsuarioModalForm:nome').fill(novoNome);
    await salvar(page, 'cadastroUsuarioModal');
    await expect(linhas(page).first()).toContainText(novoNome);
  });

  test('painel de perfis abre e fecha dentro do cadastro de usuário', async ({ page }) => {
    const usuario = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR'));
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, usuario.login);
    const painel = porId(page, 'cadastroUsuarioModalForm:perfis_panel');

    for (let vez = 0; vez < 2; vez += 1) {
      await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroUsuarioModal');
      await expect(painel).toBeHidden();
      await porId(page, 'cadastroUsuarioModalForm:perfis').click();
      await expect(painel).toBeVisible();
      await page.keyboard.press('Escape');
      await expect(painel).toBeHidden();
      await expect(porId(page, 'cadastroUsuarioModal')).toBeVisible();
      await fechar(page, 'cadastroUsuarioModal', 'botao');
    }
  });

  test('perfis', async ({ page }) => {
    const marca = cenario.unico('e2e nav ');
    cenario.perfilChamado(`${marca}a`, 'INICIO_VISUALIZAR');
    cenario.perfilChamado(`${marca}b`, 'PRODUTO_VISUALIZAR');
    await abrir(page, '/app/perfis.xhtml');
    await pesquisar(page, marca);
    await expect(linhas(page)).toHaveCount(2);
    const registros = [`${marca}a`, `${marca}b`];

    await validacaoFicaDentroDoModal(page, 'cadastroPerfilModal', 'nome');
    await reabreComOutroRegistro(page, { modal: 'cadastroPerfilModal', campo: 'nome', registros });
    await reabreComOutroRegistro(page, { modal: 'visualizarPerfilModal', registros });

    const novoNome = `${marca}a-alterado`;
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroPerfilModal');
    await porId(page, 'cadastroPerfilModalForm:nome').fill(novoNome);
    await salvar(page, 'cadastroPerfilModal');
    await expect(linhas(page).first()).toContainText(novoNome);
  });

  test('produtos', async ({ page }) => {
    const marca = cenario.unico('e2e prod ');
    const categoria = cenario.categoria();
    cenario.produtoChamado(`${marca}a`, categoria);
    cenario.produtoChamado(`${marca}b`, categoria, 2);
    await abrir(page, '/app/produtos.xhtml');
    await porId(page, 'lista:nome').fill(marca);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(2);
    await expect(linhas(page).first()).toContainText(categoria.nome);
    const registros = [`${marca}a`, `${marca}b`];

    await validacaoFicaDentroDoModal(page, 'cadastroProdutoModal', 'abas:nome');
    await reabreComOutroRegistro(page, { modal: 'cadastroProdutoModal', campo: 'abas:nome', registros });
    await reabreComOutroRegistro(page, { modal: 'visualizarProdutoModal', registros });

    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroProdutoModal');
    await porId(page, 'cadastroProdutoModalForm:abas:estoque_input').fill('7');
    await salvar(page, 'cadastroProdutoModal');
    expect(cenario.produtoNoBanco(`${marca}a`).estoque).toBe(7);
    expect(cenario.produtoNoBanco(`${marca}a`).alteradoNoBackoffice).toBe(true);

    const nome = `${marca}novo`;
    await abrirModal(page, 'lista:novo', 'cadastroProdutoModal');
    await porId(page, 'cadastroProdutoModalForm:abas:nome').fill(nome);
    await porId(page, 'cadastroProdutoModalForm:abas:descricao').fill('Incluído pela tela');
    await escolherNoSelect(page, 'cadastroProdutoModalForm:abas:categoria', categoria.nome);
    await porId(page, 'cadastroProdutoModalForm:abas:preco_input').fill('25');
    await porId(page, 'cadastroProdutoModalForm:abas:precoOriginal_input').fill('20');
    await porId(page, 'cadastroProdutoModalForm:abas:estoque_input').fill('3');
    await clicar(page, 'cadastroProdutoModalForm:salvar');
    await expect(porId(page, 'cadastroProdutoModal')).toContainText('preço original deve ser maior');
    expect(cenario.produtoNoBanco(nome)).toBeNull();

    await abrirAba(page, 'cadastroProdutoModal', 'Imagem');
    await expect(porId(page, 'cadastroProdutoModalForm:abas:semImagem')).toContainText('Nenhuma imagem');
    await anexar(page, TEXTO_COM_EXTENSAO_DE_IMAGEM);
    await expect(growl(page)).toContainText('Tipo de arquivo não permitido');
    await expect(porId(page, 'cadastroProdutoModalForm:abas:semImagem')).toBeVisible();
    await anexar(page, IMAGEM);
    await imagemCarregada(porId(page, 'cadastroProdutoModalForm:abas:previa'));
    await expect(porId(page, 'cadastroProdutoModalForm:abas:imagemNova')).toBeVisible();
    expect(await armazenamento.imagensDeTeste(), 'a imagem só vai ao bucket ao salvar').toEqual([]);

    await abrirAba(page, 'cadastroProdutoModal', 'Dados');
    await porId(page, 'cadastroProdutoModalForm:abas:nome').fill('');
    await abrirAba(page, 'cadastroProdutoModal', 'Imagem');
    await clicar(page, 'cadastroProdutoModalForm:salvar');
    await expect(porId(page, 'cadastroProdutoModal')).toBeVisible();
    await expect(porId(page, 'cadastroProdutoModal').locator('.ui-tabs-nav li.ui-state-active')).toHaveText('Dados');
    await expect(porId(page, 'cadastroProdutoModalForm:abas:nome')).toBeVisible();
    await expect(porId(page, 'cadastroProdutoModal').locator('.ui-message-error').first()).toBeVisible();
    await porId(page, 'cadastroProdutoModalForm:abas:nome').fill(nome);

    await porId(page, 'cadastroProdutoModalForm:abas:precoOriginal_input').fill('30');
    await salvar(page, 'cadastroProdutoModal');
    await expect(growl(page)).toContainText('Produto incluído');
    const nomeDaImagem = cenario.imagemDoProduto(nome);
    expect(nomeDaImagem).toMatch(/^e2e-prod-[a-z0-9]{8}novo-[a-z0-9]{8}\.png$/);
    expect(await armazenamento.existe(nomeDaImagem)).toBe(true);
    await clicar(page, 'lista:pesquisar');
    await expect(porId(page, 'lista:tabela_data')).toContainText(nome);
    const incluido = cenario.produtoNoBanco(nome);
    expect(incluido.categoria).toBe(categoria.nome);
    expect(incluido.estoque).toBe(3);
    expect(incluido.incluidoNoBackoffice).toBe(true);

    await porId(page, 'lista:nome').fill(nome);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(1);
    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarProdutoModal');
    await abrirAba(page, 'visualizarProdutoModal', 'Imagem');
    await imagemCarregada(porId(page, 'visualizarProdutoModalForm:abas:imagem'));
    await expect(porId(page, 'visualizarProdutoModalForm:abas:nomeDaImagem')).toHaveText(nomeDaImagem);
    await expect(porId(page, 'visualizarProdutoModal')).not.toContainText('http');
    await fechar(page, 'visualizarProdutoModal', 'x');

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarProdutoModal');
    await expect(porId(page, 'visualizarProdutoModal').locator('.ui-tabs-nav li.ui-state-active')).toHaveText('Dados');
    await fechar(page, 'visualizarProdutoModal', 'esc');

    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroProdutoModal');
    await abrirAba(page, 'cadastroProdutoModal', 'Imagem');
    await imagemCarregada(porId(page, 'cadastroProdutoModalForm:abas:previa'));
    await expect(porId(page, 'cadastroProdutoModalForm:abas:nomeDaImagem')).toHaveText(nomeDaImagem);
    await fechar(page, 'cadastroProdutoModal', 'botao');

    await porId(page, 'lista:nome').fill(`${marca}b`);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(1);
    await abrirAcoes(page, 'lista:tabela:0:excluir');
    await porId(page, 'lista:tabela:0:excluir').click();
    await confirmar(page);
    await esperarAjax(page);
    await expect(growl(page)).toContainText('Produto excluído');
    expect(cenario.produtoNoBanco(`${marca}b`)).toBeNull();
  });

  test('imagem do produto acompanha o commit: troca apaga a antiga, conflito não deixa sobra, exclusão apaga', async ({ page }) => {
    const produto = cenario.produtoChamado(cenario.unico('e2e img '), cenario.categoria());
    const prefixo = produto.nome.replace(/ /g, '-');
    const doProduto = async () => (await armazenamento.imagensDeTeste()).filter((nome) => nome.startsWith(`${prefixo}-`));
    await abrir(page, '/app/produtos.xhtml');
    await porId(page, 'lista:nome').fill(produto.nome);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(1);

    const trocarImagem = async () => {
      await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroProdutoModal');
      await abrirAba(page, 'cadastroProdutoModal', 'Imagem');
      await anexar(page, IMAGEM);
      await expect(porId(page, 'cadastroProdutoModalForm:abas:imagemNova')).toBeVisible();
    };

    await trocarImagem();
    await salvar(page, 'cadastroProdutoModal');
    const primeira = cenario.imagemDoProduto(produto.nome);
    expect(await doProduto()).toEqual([primeira]);

    await trocarImagem();
    await salvar(page, 'cadastroProdutoModal');
    const segunda = cenario.imagemDoProduto(produto.nome);
    expect(segunda).not.toBe(primeira);
    expect(await doProduto(), 'a antiga sai depois do commit').toEqual([segunda]);

    await trocarImagem();
    cenario.mudarProdutoPorOutraPessoa(produto);
    await clicar(page, 'cadastroProdutoModalForm:salvar');
    await expect(porId(page, 'cadastroProdutoModal')).toContainText('alterado por outra pessoa');
    await fechar(page, 'cadastroProdutoModal', 'botao');
    expect(cenario.imagemDoProduto(produto.nome)).toBe(segunda);
    expect(await doProduto(), 'conflito não deixa imagem nova no bucket').toEqual([segunda]);

    await clicar(page, 'lista:pesquisar');
    await abrirAcoes(page, 'lista:tabela:0:excluir');
    await porId(page, 'lista:tabela:0:excluir').click();
    await confirmar(page);
    await esperarAjax(page);
    await expect(growl(page)).toContainText('Produto excluído');
    expect(cenario.produtoNoBanco(produto.nome)).toBeNull();
    expect(await doProduto(), 'a exclusão apaga a imagem').toEqual([]);
  });

  test('produto em seção não é excluído e a mensagem diz em qual seção está', async ({ page }) => {
    const produto = cenario.produtoChamado(cenario.unico('e2e em secao '), cenario.categoria());
    const secao = cenario.secaoComProdutos(produto);
    await abrir(page, '/app/produtos.xhtml');
    await porId(page, 'lista:nome').fill(produto.nome);
    await clicar(page, 'lista:pesquisar');
    await expect(linhas(page)).toHaveCount(1);
    await abrirAcoes(page, 'lista:tabela:0:excluir');
    await porId(page, 'lista:tabela:0:excluir').click();
    await confirmar(page);
    await esperarAjax(page);
    await expect(growl(page)).toContainText(`Este produto está na seção ${secao.titulo}. Retire-o da seção ou inative-o.`);
    expect(cenario.produtoNoBanco(produto.nome)).not.toBeNull();
  });

  test('pesquisar volta para a primeira página', async ({ page }) => {
    const marca = cenario.unico('e2e.pag');
    const perfil = cenario.perfil('INICIO_VISUALIZAR');
    for (let numero = 10; numero < 22; numero += 1) {
      cenario.usuarioChamado(`${marca}x${numero}`, perfil);
    }
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, marca);
    await expect(linhas(page)).toHaveCount(10);

    await page.locator('[id="lista:tabela"] .ui-paginator-next').first().click();
    await esperarAjax(page);
    await expect(linhas(page)).toHaveCount(2);

    await pesquisar(page, marca);
    await expect(linhas(page)).toHaveCount(10);
    await expect(linhas(page).first()).toContainText(`${marca}x10`);

    await clicar(page, 'lista:limpar');
    await expect(porId(page, 'lista:texto')).toHaveValue('');
  });

  test('inclui usuário pelo modal', async ({ page }) => {
    const perfil = cenario.perfil('INICIO_VISUALIZAR');
    const login = cenario.unico('e2e.modal');
    await abrir(page, '/app/usuarios.xhtml');

    await abrirModal(page, 'lista:novo', 'cadastroUsuarioModal');
    await porId(page, 'cadastroUsuarioModalForm:login').fill(login);
    await porId(page, 'cadastroUsuarioModalForm:nome').fill('Incluído pelo modal');
    await escolherPerfil(page, perfil);
    await porId(page, 'cadastroUsuarioModalForm:senha').fill('Modal1234');
    await porId(page, 'cadastroUsuarioModalForm:confirmacao').fill('Modal1234');
    await salvar(page, 'cadastroUsuarioModal');

    await expect(growl(page)).toContainText('Usuário incluído');
    expect(cenario.usuarioNoBanco(login)).not.toBeNull();
  });

  test('validação e conflito de versão ficam no modal', async ({ page }) => {
    const alvo = cenario.usuario(cenario.perfil('INICIO_VISUALIZAR'));
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, alvo.login);
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroUsuarioModal');
    await porId(page, 'cadastroUsuarioModalForm:nome').fill('Novo nome');
    await porId(page, 'cadastroUsuarioModalForm:senha').fill('fraca');
    await porId(page, 'cadastroUsuarioModalForm:confirmacao').fill('fraca');

    await clicar(page, 'cadastroUsuarioModalForm:salvar');
    await expect(porId(page, 'cadastroUsuarioModal')).toBeVisible();
    await expect(porId(page, 'cadastroUsuarioModal')).toContainText('8 caracteres');

    cenario.renomear(alvo, 'Mudado por outra pessoa');
    await porId(page, 'cadastroUsuarioModalForm:senha').fill('');
    await porId(page, 'cadastroUsuarioModalForm:confirmacao').fill('');
    await clicar(page, 'cadastroUsuarioModalForm:salvar');

    await expect(porId(page, 'cadastroUsuarioModal')).toBeVisible();
    await expect(porId(page, 'cadastroUsuarioModal')).toContainText('alterado por outra pessoa');
    expect(cenario.usuarioNoBanco(alvo.login).nome).toBe('Mudado por outra pessoa');
  });

  test('sem concessão sobre o usuário o servidor recusa mesmo com o botão na tela', async ({ page }) => {
    const operador = cenario.usuario(cenario.perfil('USUARIO_VISUALIZAR', 'USUARIO_ALTERAR', 'USUARIO_EXCLUIR'));
    await trocarDeUsuario(page, operador);
    const salvo = cenario.usuario(cenario.perfil('USUARIO_VISUALIZAR'));
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, salvo.login);
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroUsuarioModal');

    cenario.trocarPerfis(salvo, cenario.perfilAdministrador());
    await porId(page, 'cadastroUsuarioModalForm:nome').fill('Rebaixado');
    await Promise.all([page.waitForURL(ACESSO_NEGADO), porId(page, 'cadastroUsuarioModalForm:salvar').click()]);

    expect(cenario.usuarioNoBanco(salvo.login).nome).toBe(salvo.nome);
    for (const acao of ACOES_RECUSADAS) {
      const alvo = cenario.usuario(cenario.perfil('USUARIO_VISUALIZAR'));
      await abrir(page, '/app/usuarios.xhtml');
      await pesquisar(page, alvo.login);
      cenario.trocarPerfis(alvo, cenario.perfilAdministrador());

      await acionarRecusado(page, acao);

      const depois = cenario.usuarioNoBanco(alvo.login);
      expect(depois, acao).not.toBeNull();
      expect(depois.administrador, acao).toBe(true);
    }
  });

  test('sem concessão sobre o perfil o servidor recusa mesmo com o botão na tela', async ({ page }) => {
    const operador = cenario.usuario(cenario.perfil('PERFIL_VISUALIZAR', 'PERFIL_ALTERAR', 'PERFIL_EXCLUIR',
      'PRODUTO_VISUALIZAR'));
    await trocarDeUsuario(page, operador);
    const salvo = cenario.perfil('PRODUTO_VISUALIZAR');
    await abrir(page, '/app/perfis.xhtml');
    await pesquisar(page, salvo.nome);
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroPerfilModal');

    cenario.tornarAdministrador(salvo);
    await porId(page, 'cadastroPerfilModalForm:nome').fill('e2e rebaixado');
    await Promise.all([page.waitForURL(ACESSO_NEGADO), porId(page, 'cadastroPerfilModalForm:salvar').click()]);

    expect(cenario.perfilNoBanco(salvo).nome).toBe(salvo.nome);
    for (const acao of ACOES_RECUSADAS) {
      const alvo = cenario.perfil('PRODUTO_VISUALIZAR');
      await abrir(page, '/app/perfis.xhtml');
      await pesquisar(page, alvo.nome);
      cenario.tornarAdministrador(alvo);

      await acionarRecusado(page, acao);

      const depois = cenario.perfilNoBanco(alvo);
      expect(depois, acao).not.toBeNull();
      expect(depois.administrador, acao).toBe(true);
    }
  });
});
