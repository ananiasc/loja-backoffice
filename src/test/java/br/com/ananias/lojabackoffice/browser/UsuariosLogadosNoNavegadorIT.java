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
class UsuariosLogadosNoNavegadorIT {

    @LocalServerPort
    private int porta;

    @Autowired
    private Cenario cenario;

    private TelaDoBackoffice tela;
    private TelaDoBackoffice outraTela;

    @BeforeEach
    void abrirTelas() {
        tela = new TelaDoBackoffice(NavegadorChromium.abrir(), porta);
        outraTela = new TelaDoBackoffice(NavegadorChromium.abrir(), porta);
    }

    @AfterEach
    void conferirConsoleEFechar() {
        tela.close();
        outraTela.close();
        Assertions.assertThat(tela.problemas()).as("CSP e console").isEmpty();
        Assertions.assertThat(outraTela.problemas()).as("CSP e console").isEmpty();
    }

    @Test
    void filtraPorNomeELoginLimpaEEncerraAsSessoesDoOutroUsuario() {
        Usuario outro = cenario.usuario(Cenario.unico("log"), cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        outraTela.entrar(outro.getLogin(), Cenario.SENHA);
        tela.entrar(ADMIN, SENHA_ADMIN);
        tela.abrir("/app/administracao/usuariosLogados.xhtml");

        tela.id("lista:login").fill(outro.getLogin());
        tela.clicar("lista:pesquisar");
        assertThat(tela.linhas()).hasCount(1);
        assertThat(tela.linhas().first()).containsText(outro.getLogin());

        tela.clicar("lista:limpar");
        assertThat(tela.id("lista:login")).hasValue("");
        assertThat(tela.pagina().locator("[id='lista:tabela_data']")).containsText(ADMIN);

        tela.id("lista:nome").fill(outro.getNome().toUpperCase());
        tela.clicar("lista:pesquisar");
        assertThat(tela.linhas()).hasCount(1);
        assertThat(tela.id("lista:tabela:0:encerrar")).isVisible();

        tela.id("lista:tabela:0:encerrar").click();
        tela.pagina().locator(".ui-confirmdialog-yes").click();
        tela.esperarAjax();
        assertThat(tela.id("lista:tabela_data")).not().containsText(outro.getLogin());

        outraTela.abrir("/app/inicio.xhtml");
        assertThat(outraTela.pagina()).hasURL(Pattern.compile(".*/login\\.xhtml.*"));
    }
}
