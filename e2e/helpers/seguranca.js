const { expect } = require('@playwright/test');

const ACESSO_NEGADO = /\/acessoNegado\.xhtml$/;
const RECURSO_COM_ERRO = /Failed to load resource/;
const AVISOS_CONHECIDOS = [/Permissions policy violation: unload is not allowed/];

const errosEsperados = new WeakMap();

async function vigiarCsp(page) {
  const violacoes = [];
  await page.exposeFunction('__registrarViolacaoCsp', (violacao) => violacoes.push(violacao));
  await page.addInitScript(() => {
    document.addEventListener('securitypolicyviolation', (evento) => {
      window.__registrarViolacaoCsp(
        `${location.pathname} ${evento.effectiveDirective} ${evento.blockedURI || 'inline'} ${evento.sourceFile || ''}:${evento.lineNumber || ''}`,
      );
    });
  });
  page.on('console', (mensagem) => {
    if (/Content Security Policy/i.test(mensagem.text())) {
      violacoes.push(`${page.url()} console: ${mensagem.text()}`);
    }
  });
  return violacoes;
}

function erroEsperado(page, mensagem) {
  const caminhos = errosEsperados.get(page) || new Set();
  if (!RECURSO_COM_ERRO.test(mensagem.text())) {
    return false;
  }
  const url = mensagem.location().url || page.url();
  return caminhos.has(new URL(url).pathname);
}

async function vigiar(page) {
  const problemas = await vigiarCsp(page);
  page.on('pageerror', (erro) => problemas.push(`${page.url()} erro de JS: ${erro.message}`));
  page.on('console', (mensagem) => {
    if (mensagem.type() !== 'error') {
      return;
    }
    if (AVISOS_CONHECIDOS.some((aviso) => aviso.test(mensagem.text())) || erroEsperado(page, mensagem)) {
      return;
    }
    problemas.push(`${page.url()} console: ${mensagem.text()}`);
  });
  page.on('response', (resposta) => {
    if (resposta.status() >= 500) {
      problemas.push(`${resposta.status()} ${resposta.url()}`);
    }
  });
  return problemas;
}

async function abrirEsperandoErro(page, caminho) {
  const caminhos = errosEsperados.get(page) || new Set();
  caminhos.add(new URL(caminho, 'http://base').pathname);
  errosEsperados.set(page, caminhos);
  const resposta = await page.goto(caminho);
  await page.waitForLoadState('networkidle');
  return resposta;
}

async function esperarAcessoNegado(page, caminho) {
  await page.goto(caminho);
  await expect(page, `${caminho} deveria ser negado`).toHaveURL(ACESSO_NEGADO);
  await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible();
}

module.exports = { vigiar, vigiarCsp, abrirEsperandoErro, esperarAcessoNegado, ACESSO_NEGADO };
