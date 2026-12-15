package br.com.ananias.lojabackoffice.e2e;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.SameSiteAttribute;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.List;
import java.util.regex.Pattern;

import static br.com.ananias.lojabackoffice.e2e.TesteDeIntegracao.ADMIN;
import static br.com.ananias.lojabackoffice.e2e.TesteDeIntegracao.SENHA_ADMIN;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@TesteDeIntegracao
class LoginNoNavegadorIT {

    private static final Pattern NO_LOGIN = Pattern.compile(".*/login\\.xhtml.*");
    private static final Pattern CREDENCIAIS = Pattern.compile(".*/login\\.xhtml\\?erro=credenciais$");
    private static final Pattern NO_INICIO = Pattern.compile(".*/app/inicio\\.xhtml.*");

    @LocalServerPort
    private int porta;

    @Autowired
    private Cenario cenario;

    private TelaDoBackoffice tela;

    @BeforeEach
    void abrirTela() {
        tela = new TelaDoBackoffice(NavegadorChromium.abrir(), porta);
    }

    @AfterEach
    void conferirConsoleEFechar() {
        tela.close();
        Assertions.assertThat(tela.problemas()).as("CSP e console").isEmpty();
    }

    @Test
    void entraComASenhaCertaESai() {
        tela.entrar(ADMIN, SENHA_ADMIN);

        assertThat(tela.pagina()).hasURL(NO_INICIO);
        assertThat(tela.id("usuario")).isVisible();

        tela.sair();

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml\\?saiu=1$"));
        assertThat(tela.id("aviso")).containsText("Você saiu do painel.");
        tela.abrir("/app/usuarios.xhtml");
        assertThat(tela.pagina()).hasURL(NO_LOGIN);
    }

    @Test
    void semLoginTodaPaginaVaiParaOLogin() {
        for (String caminho : List.of("/", "/app/inicio.xhtml", "/app/produtos.xhtml", "/app/usuarios.xhtml",
                "/app/perfis.xhtml", "/app/administracao/usuariosLogados.xhtml", "/app/aparencia.xhtml",
                "/app/alterarSenha.xhtml", "/actuator/info", "/qualquer/coisa.xhtml", "/naoexiste",
                "/template/templatePaginaBackoffice.xhtml", "/fragmentos/usuario/cadastroUsuarioModal.xhtml")) {
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml$"));
            assertThat(tela.id("entrar")).isVisible();
        }
    }

    @Test
    void senhaErradaUsuarioInexistenteInativoESemPerfilRecebemAMesmaMensagem() {
        Usuario inativo = cenario.inativar(
                cenario.usuario(Cenario.unico("inativo"), cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR)));
        Usuario semPerfilAtivo = cenario.usuario(cenario.perfilInativo());
        List<List<String>> tentativas = List.of(
                List.of(ADMIN, "SenhaErrada1"),
                List.of(Cenario.unico("ninguem"), "SenhaErrada1"),
                List.of(inativo.getLogin(), Cenario.SENHA),
                List.of(semPerfilAtivo.getLogin(), Cenario.SENHA));

        for (List<String> tentativa : tentativas) {
            tela.entrar(tentativa.get(0), tentativa.get(1));
            assertThat(tela.pagina()).hasURL(CREDENCIAIS);
            assertThat(tela.id("erro")).hasText(SegurancaConst.MENSAGEM_FALHA);
        }
        tela.abrir("/app/inicio.xhtml");
        assertThat(tela.pagina()).hasURL(NO_LOGIN);
    }

    @Test
    void loginComFormularioDeOutraSessaoNaoEntra() {
        tela.abrir("/login.xhtml");
        tela.apagarCookies();
        tela.pagina().fill("#usuario", ADMIN);
        tela.pagina().fill("#senha", SENHA_ADMIN);
        tela.pagina().waitForNavigation(() -> tela.pagina().click("#entrar"));

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml\\?expirou=1$"));
        assertThat(tela.id("aviso")).containsText("Sua sessão expirou.");
        tela.abrir("/app/inicio.xhtml");
        assertThat(tela.pagina()).hasURL(NO_LOGIN);
    }

    @Test
    void cookieDaSessaoEHttpOnlySameSiteETrocaNoLogin() {
        tela.abrir("/login.xhtml");
        Cookie antes = tela.cookieDaSessao();

        tela.entrar(ADMIN, SENHA_ADMIN);
        Cookie depois = tela.cookieDaSessao();

        Assertions.assertThat(antes).isNotNull();
        Assertions.assertThat(depois.httpOnly).isTrue();
        Assertions.assertThat(depois.sameSite).isEqualTo(SameSiteAttribute.LAX);
        Assertions.assertThat(depois.value).isNotEqualTo(antes.value);
    }

    @Test
    void logoutSoPeloBotao() {
        tela.entrar(ADMIN, SENHA_ADMIN);
        Cookie logado = tela.cookieDaSessao();

        tela.abrirEsperandoErro("/logout");
        tela.abrir("/app/inicio.xhtml");
        assertThat(tela.pagina()).hasURL(NO_INICIO);

        tela.sair();

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml\\?saiu=1$"));
        Assertions.assertThat(tela.cookieDaSessao().value).isNotEqualTo(logado.value);
        tela.abrir("/app/inicio.xhtml");
        assertThat(tela.pagina()).hasURL(NO_LOGIN);
    }

    @Test
    void novoLoginEncerraASessaoAnterior() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        try (TelaDoBackoffice outraTela = new TelaDoBackoffice(NavegadorChromium.abrir(), porta)) {
            tela.entrar(usuario.getLogin(), Cenario.SENHA);
            assertThat(tela.pagina()).hasURL(NO_INICIO);

            outraTela.entrar(usuario.getLogin(), Cenario.SENHA);
            tela.abrir("/app/inicio.xhtml");

            assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml\\?encerrada=1$"));
            assertThat(tela.id("aviso")).containsText("Sua sessão foi encerrada.");
            outraTela.abrir("/app/inicio.xhtml");
            assertThat(outraTela.pagina()).hasURL(NO_INICIO);
            Assertions.assertThat(outraTela.problemas()).as("CSP e console").isEmpty();
        }
    }

    @Test
    void limitaTentativasPorUsuario() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        for (int tentativa = 0; tentativa < SegurancaConst.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            tela.entrar(usuario.getLogin(), "SenhaErrada1");
            assertThat(tela.pagina()).hasURL(CREDENCIAIS);
        }

        tela.entrar(usuario.getLogin(), Cenario.SENHA);

        assertThat(tela.pagina()).hasURL(CREDENCIAIS);
        assertThat(tela.id("erro")).hasText(SegurancaConst.MENSAGEM_FALHA);
        tela.entrar(ADMIN, SENHA_ADMIN);
        assertThat(tela.pagina()).hasURL(NO_INICIO);
    }
}
