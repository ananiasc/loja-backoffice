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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@TesteDeIntegracao
class PermissoesNoNavegadorIT {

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
    void quemSoVeProdutosNaoTemBotoesDeEscritaNemMenuDeAcesso() {
        Usuario leitor = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR,
                CodigoPermissao.PRODUTO_VISUALIZAR));
        tela.entrar(leitor.getLogin(), Cenario.SENHA);

        assertThat(tela.linkDoMenu("/app/inicio.xhtml")).hasCount(1);
        assertThat(tela.linkDoMenu("/app/produtos.xhtml")).hasCount(1);
        assertThat(tela.linkDoMenu("/app/usuarios.xhtml")).hasCount(0);
        assertThat(tela.linkDoMenu("/app/perfis.xhtml")).hasCount(0);
        assertThat(tela.linkDoMenu("/app/administracao/usuariosLogados.xhtml")).hasCount(0);
        assertThat(tela.linkDoMenu("/app/aparencia.xhtml")).hasCount(0);

        tela.abrir("/app/produtos.xhtml");
        assertThat(tela.linhas().first()).isVisible();
        assertThat(tela.id("lista:novo")).hasCount(0);
        assertThat(tela.id("lista:tabela:0:visualizar")).hasCount(1);
        assertThat(tela.id("lista:tabela:0:alterar")).hasCount(0);
        assertThat(tela.id("lista:tabela:0:excluir")).hasCount(0);

        tela.abrirModal("lista:tabela:0:visualizar", "visualizarProdutoModal");
        tela.fechar("visualizarProdutoModal", FormaDeFechar.ESC);

        tela.abrir("/app/usuarios.xhtml");
        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/acessoNegado\\.xhtml.*"));
    }

    @Test
    void quemSoVeUsuariosNaoTemBotoesDeEscrita() {
        Usuario leitor = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        tela.entrar(leitor.getLogin(), Cenario.SENHA);

        assertThat(tela.linkDoMenu("/app/usuarios.xhtml")).hasCount(1);
        assertThat(tela.linkDoMenu("/app/produtos.xhtml")).hasCount(0);
        assertThat(tela.linkDoMenu("/app/perfis.xhtml")).hasCount(0);

        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(leitor.getLogin());
        assertThat(tela.linhas()).hasCount(1);
        assertThat(tela.id("lista:novo")).hasCount(0);
        assertThat(tela.id("lista:tabela:0:visualizar")).hasCount(1);
        assertThat(tela.id("lista:tabela:0:alterar")).hasCount(0);
        assertThat(tela.id("lista:tabela:0:excluir")).hasCount(0);
    }
}
