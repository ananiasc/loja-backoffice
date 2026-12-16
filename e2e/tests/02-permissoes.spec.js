const { test, expect } = require('../helpers/fixtures');
const cenario = require('../helpers/cenario');
const { entrar } = require('../helpers/login');
const { abrir, porId, clicar, linkDoMenu } = require('../helpers/primefaces');
const { abrirEsperandoErro, esperarAcessoNegado, ACESSO_NEGADO } = require('../helpers/seguranca');
const { linhas, pesquisar, abrirModal, fechar } = require('../helpers/dialogos');

const PAGINAS = ['/app/inicio.xhtml', '/app/produtos.xhtml', '/app/categorias.xhtml', '/app/secoes.xhtml', '/app/estilos.xhtml', '/app/clientes.xhtml', '/app/usuarios.xhtml', '/app/perfis.xhtml',
  '/app/administracao/usuariosLogados.xhtml', '/app/aparencia.xhtml', '/app/alterarSenha.xhtml'];

function terminaEm(caminho) {
  return new RegExp(`${caminho.replace(/\./g, '\\.')}$`);
}

async function entrarComo(page, ...codigos) {
  const usuario = cenario.usuario(cenario.perfil(...codigos));
  await entrar(page, { login: usuario.login, senha: cenario.SENHA });
  return usuario;
}

test.describe.serial('Permissões', () => {
  test('quem só vê produtos não tem botões de escrita nem menu de acesso', async ({ page }) => {
    cenario.produtoChamado(cenario.unico('e2e leitura '), cenario.categoria());
    await entrarComo(page, 'INICIO_VISUALIZAR', 'PRODUTO_VISUALIZAR');

    await expect(linkDoMenu(page, '/app/inicio.xhtml')).toHaveCount(1);
    await expect(linkDoMenu(page, '/app/produtos.xhtml')).toHaveCount(1);
    for (const caminho of ['/app/categorias.xhtml', '/app/secoes.xhtml', '/app/estilos.xhtml', '/app/clientes.xhtml', '/app/usuarios.xhtml', '/app/perfis.xhtml',
      '/app/administracao/usuariosLogados.xhtml', '/app/aparencia.xhtml']) {
      await expect(linkDoMenu(page, caminho)).toHaveCount(0);
    }

    await abrir(page, '/app/produtos.xhtml');
    await expect(linhas(page).first()).toBeVisible();
    await expect(porId(page, 'lista:novo')).toHaveCount(0);
    await expect(porId(page, 'lista:tabela:0:visualizar')).toHaveCount(1);
    await expect(porId(page, 'lista:tabela:0:alterar')).toHaveCount(0);
    await expect(porId(page, 'lista:tabela:0:excluir')).toHaveCount(0);

    await abrirModal(page, 'lista:tabela:0:visualizar', 'visualizarProdutoModal');
    await fechar(page, 'visualizarProdutoModal', 'esc');

    await abrir(page, '/app/usuarios.xhtml');
    await expect(page).toHaveURL(ACESSO_NEGADO);
  });

  test('quem só vê usuários não tem botões de escrita', async ({ page }) => {
    const leitor = await entrarComo(page, 'USUARIO_VISUALIZAR');

    await expect(linkDoMenu(page, '/app/usuarios.xhtml')).toHaveCount(1);
    await expect(linkDoMenu(page, '/app/produtos.xhtml')).toHaveCount(0);
    await expect(linkDoMenu(page, '/app/perfis.xhtml')).toHaveCount(0);

    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, leitor.login);
    await expect(linhas(page)).toHaveCount(1);
    await expect(porId(page, 'lista:novo')).toHaveCount(0);
    await expect(porId(page, 'lista:tabela:0:visualizar')).toHaveCount(1);
    await expect(porId(page, 'lista:tabela:0:alterar')).toHaveCount(0);
    await expect(porId(page, 'lista:tabela:0:excluir')).toHaveCount(0);
  });

  test('administrador vê todo o menu e abre toda página', async ({ page }) => {
    await entrar(page);

    for (const caminho of PAGINAS) {
      await expect(linkDoMenu(page, caminho)).toHaveCount(1);
    }
    for (const caminho of PAGINAS) {
      await abrir(page, caminho);
      await expect(page).toHaveURL(terminaEm(caminho));
    }
    await abrir(page, '/login.xhtml');
    await expect(page).toHaveURL(/\/app\/inicio\.xhtml$/);
  });

  test('usuário só vê e abre o que o perfil permite', async ({ page }) => {
    const produto = cenario.produtoChamado(cenario.unico('e2e visivel '), cenario.categoria());
    await entrarComo(page, 'PRODUTO_VISUALIZAR');

    await expect(page).toHaveURL(/\/app\/produtos\.xhtml$/);
    await porId(page, 'lista:nome').fill(produto.nome);
    await clicar(page, 'lista:pesquisar');
    await expect(porId(page, 'lista:tabela_data')).toContainText(produto.nome);
    await expect(linkDoMenu(page, '/app/alterarSenha.xhtml')).toHaveCount(1);
    for (const caminho of ['/app/inicio.xhtml', '/app/usuarios.xhtml', '/app/perfis.xhtml',
      '/app/administracao/usuariosLogados.xhtml', '/app/aparencia.xhtml']) {
      await expect(linkDoMenu(page, caminho)).toHaveCount(0);
      await esperarAcessoNegado(page, caminho);
    }
    for (const caminho of ['/actuator/info', '/naoexiste']) {
      await abrir(page, caminho);
      await expect(page).toHaveURL(ACESSO_NEGADO);
    }
    await abrir(page, '/app/alterarSenha.xhtml');
    await expect(page).toHaveURL(/\/app\/alterarSenha\.xhtml$/);
  });

  test('listagem exige a permissão de visualizar', async ({ page }) => {
    await entrarComo(page, 'INICIO_VISUALIZAR');

    for (const caminho of ['/app/usuarios.xhtml', '/app/perfis.xhtml', '/app/produtos.xhtml', '/app/categorias.xhtml',
      '/app/secoes.xhtml', '/app/estilos.xhtml', '/app/clientes.xhtml']) {
      await abrir(page, caminho);
      await expect(page).toHaveURL(ACESSO_NEGADO);
    }
  });

  test('incluir e alterar são permissões separadas', async ({ page }) => {
    const soAltera = await entrarComo(page, 'USUARIO_VISUALIZAR', 'USUARIO_ALTERAR');
    await abrir(page, '/app/usuarios.xhtml');
    await pesquisar(page, soAltera.login);

    await expect(porId(page, 'lista:novo')).toHaveCount(0);
    await expect(porId(page, 'lista:tabela:0:alterar')).toHaveCount(1);
    await expect(porId(page, 'lista:tabela:0:excluir')).toHaveCount(0);
    await abrirModal(page, 'lista:tabela:0:alterar', 'cadastroUsuarioModal');
    await expect(porId(page, 'cadastroUsuarioModalForm:login')).toHaveValue(soAltera.login);
    await fechar(page, 'cadastroUsuarioModal', 'botao');
  });

  test('páginas antigas, templates e fragmentos não abrem pela URL', async ({ page }) => {
    await entrar(page);

    for (const caminho of ['/app/usuario/listar.xhtml', '/app/usuario/cadastro.xhtml',
      '/app/usuario/visualizar.xhtml?id=1', '/app/perfil/listar.xhtml', '/app/perfil/cadastro.xhtml?id=1',
      '/app/perfil/visualizar.xhtml?id=1', '/app/senha.xhtml', '/app/administracao/sessoes.xhtml',
      '/erro.xhtml', '/fragmentos/modal.xhtml', '/template/layout.xhtml',
      '/template/templatePaginaBackoffice.xhtml', '/template/templateModalBackoffice.xhtml',
      '/fragmentos/usuario/cadastroUsuarioModal.xhtml', '/fragmentos/usuario/visualizarUsuarioModal.xhtml',
      '/fragmentos/perfil/cadastroPerfilModal.xhtml', '/fragmentos/produto/cadastroProdutoModal.xhtml']) {
      await abrir(page, caminho);
      await expect(page, caminho).toHaveURL(ACESSO_NEGADO);
      const conteudo = await page.content();
      for (const fonte of ['ui:decorate', 'ui:composition', 'ui:insert']) {
        expect(conteudo, caminho).not.toContain(fonte);
      }
    }
    for (const caminho of ['/WEB-INF/x.xhtml', '/META-INF/faces-config.xml', '/faces/app/inicio.xhtml',
      '/app/inicio.jsf', '/resources/app/backoffice.js']) {
      await abrirEsperandoErro(page, caminho);
      const conteudo = await page.content();
      for (const fonte of ['ui:composition', 'ui:insert', '<faces-config']) {
        expect(conteudo, caminho).not.toContain(fonte);
      }
    }
  });

  test('cabeçalhos de segurança e página de erro sem detalhes', async ({ page }) => {
    await entrar(page);

    for (const caminho of ['/app/inicio.xhtml', '/login.xhtml', '/acessoNegado.xhtml',
      '/jakarta.faces.resource/naoexiste.js.xhtml', '/actuator/naoexiste']) {
      const resposta = await abrirEsperandoErro(page, caminho);
      const cabecalhos = resposta.headers();
      const politica = cabecalhos['content-security-policy'];
      expect(politica, caminho).toContain("script-src 'self'");
      expect(politica, caminho).toContain("frame-ancestors 'self'");
      expect(politica, caminho).toContain("object-src 'none'");
      expect(politica, caminho).not.toContain('unsafe-eval');
      expect(politica.replace(/style-src[^;]*;/, ''), caminho).not.toContain('unsafe-inline');
      expect(cabecalhos['x-frame-options'], caminho).toBe('SAMEORIGIN');
      expect(cabecalhos['x-content-type-options'], caminho).toBe('nosniff');
      expect(cabecalhos['referrer-policy'], caminho).toBe('strict-origin-when-cross-origin');
      expect(cabecalhos['permissions-policy'], caminho).toBeTruthy();
    }

    const naoEncontrada = await abrirEsperandoErro(page, '/actuator/naoexiste');
    expect(naoEncontrada.status()).toBe(404);
    await expect(page.locator('h1')).toHaveText('Página não encontrada');
    const conteudo = await page.content();
    expect(conteudo).not.toContain('Exception');
    expect(conteudo).not.toContain('at br.com');
  });

  test('monitoramento exige permissão própria', async ({ page, outraPagina }) => {
    await abrir(page, '/actuator/health');
    expect(await page.content()).toContain('UP');
    expect(await page.content()).not.toContain('components');

    await entrarComo(page, 'INICIO_VISUALIZAR');
    await abrir(page, '/actuator/health');
    expect(await page.content()).not.toContain('components');
    await abrir(page, '/actuator/info');
    await expect(page).toHaveURL(ACESSO_NEGADO);

    await entrarComo(outraPagina, 'MONITORAMENTO_VISUALIZAR');
    await abrir(outraPagina, '/actuator/health');
    expect(await outraPagina.content()).toContain('components');
    expect(await outraPagina.content()).toContain('PostgreSQL');
    const info = await abrir(outraPagina, '/actuator/info');
    expect(info.status()).toBe(200);
  });
});
