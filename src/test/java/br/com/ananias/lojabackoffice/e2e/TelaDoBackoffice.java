package br.com.ananias.lojabackoffice.e2e;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.LoadState;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public class TelaDoBackoffice implements AutoCloseable {

    private static final String VIGIA_DE_CSP = "document.addEventListener('securitypolicyviolation', "
            + "e => console.error('CSP-VIOLACAO ' + e.violatedDirective + ' ' + e.blockedURI));";
    private static final String RECURSO_COM_ERRO = "Failed to load resource";
    private static final String COOKIE_DA_SESSAO = "LOJA_BO_SESSAO";
    private static final String AJAX_PARADO = "() => !window.PrimeFaces || PrimeFaces.ajax.Queue.isEmpty()";

    private final String base;
    private final BrowserContext contexto;
    private final Page pagina;
    private final List<String> problemas = new ArrayList<>();

    public TelaDoBackoffice(Browser navegador, int porta) {
        this.base = "http://localhost:" + porta;
        this.contexto = navegador.newContext();
        this.contexto.addInitScript(VIGIA_DE_CSP);
        this.pagina = contexto.newPage();
        pagina.onConsoleMessage(mensagem -> {
            if ("error".equals(mensagem.type())) {
                problemas.add(pagina.url() + " console: " + mensagem.text());
            }
        });
        pagina.onPageError(erro -> problemas.add(pagina.url() + " pageerror: " + erro));
    }

    public Page pagina() {
        return pagina;
    }

    public List<String> problemas() {
        return problemas;
    }

    public Response abrir(String caminho) {
        Response resposta = pagina.navigate(base + caminho);
        pagina.waitForLoadState(LoadState.NETWORKIDLE);
        return resposta;
    }

    public Response abrirEsperandoErro(String caminho) {
        int antes = problemas.size();
        Response resposta = abrir(caminho);
        problemas.subList(antes, problemas.size()).removeIf(problema -> problema.contains(RECURSO_COM_ERRO));
        return resposta;
    }

    public void entrar(String login, String senha) {
        abrir("/login.xhtml");
        pagina.fill("#usuario", login);
        pagina.fill("#senha", senha);
        pagina.waitForNavigation(() -> pagina.click("#entrar"));
        pagina.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public Cookie cookieDaSessao() {
        return contexto.cookies().stream()
                .filter(cookie -> COOKIE_DA_SESSAO.equals(cookie.name))
                .findFirst()
                .orElse(null);
    }

    public void apagarCookies() {
        contexto.clearCookies();
    }

    public void sair() {
        pagina.waitForNavigation(() -> pagina.click("#sair button"));
        pagina.waitForLoadState(LoadState.NETWORKIDLE);
    }

    public Locator id(String id) {
        return pagina.locator("[id='" + id + "']");
    }

    public void clicar(String id) {
        id(id).click();
        esperarAjax();
    }

    public void abrirModal(String botao, String modal) {
        clicar(botao);
        assertThat(id(modal)).isVisible();
    }

    public void fechar(String modal, FormaDeFechar forma) {
        switch (forma) {
            case ESC -> pagina.keyboard().press("Escape");
            case X -> id(modal).locator(".ui-dialog-titlebar-close").click();
            case BOTAO -> id(modal + "Form:fechar").click();
        }
        assertThat(id(modal)).isHidden();
    }

    public void pesquisar(String texto) {
        id("lista:texto").fill(texto);
        clicar("lista:pesquisar");
    }

    public Locator linhas() {
        return pagina.locator("[id='lista:tabela_data'] > tr");
    }

    public String primeiraCelula(int linha) {
        return linhas().nth(linha).locator("td").first().innerText().strip();
    }

    public Locator linkDoMenu(String caminho) {
        return pagina.locator("[id='menu'] a[href$='" + caminho + "']");
    }

    public void esperarAjax() {
        pagina.waitForFunction(AJAX_PARADO);
    }

    @Override
    public void close() {
        contexto.close();
    }
}
