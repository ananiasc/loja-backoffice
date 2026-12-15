package br.com.ananias.lojabackoffice.browser;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.regex.Pattern;

import static br.com.ananias.lojabackoffice.TesteDeIntegracao.ADMIN;
import static br.com.ananias.lojabackoffice.TesteDeIntegracao.SENHA_ADMIN;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@TesteDeIntegracao
class LoginNoNavegadorIT {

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

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/app/inicio\\.xhtml.*"));
        assertThat(tela.id("usuario")).isVisible();

        tela.sair();

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml.*"));
        tela.abrir("/app/usuarios.xhtml");
        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml.*"));
    }

    @Test
    void recusaASenhaErrada() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));

        tela.entrar(usuario.getLogin(), "Errada12345");

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml.*"));
        assertThat(tela.id("erro")).isVisible();
        tela.abrir("/app/inicio.xhtml");
        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml.*"));
    }
}
