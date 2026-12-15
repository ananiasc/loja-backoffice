package br.com.ananias.lojabackoffice.browser;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.util.List;

import static br.com.ananias.lojabackoffice.TesteDeIntegracao.ADMIN;
import static br.com.ananias.lojabackoffice.TesteDeIntegracao.SENHA_ADMIN;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

@TesteDeIntegracao
class CadastrosEmModaisIT {

    private static final List<FormaDeFechar> FORMAS = List.of(FormaDeFechar.ESC, FormaDeFechar.X,
            FormaDeFechar.BOTAO, FormaDeFechar.ESC);
    private static final List<Integer> LINHAS = List.of(0, 1, 0, 1);

    @LocalServerPort
    private int porta;

    @Autowired
    private Cenario cenario;

    private TelaDoBackoffice tela;
    private List<String> registros;

    @BeforeEach
    void entrarComoAdministrador() {
        tela = new TelaDoBackoffice(NavegadorChromium.abrir(), porta);
        tela.entrar(ADMIN, SENHA_ADMIN);
    }

    @AfterEach
    void conferirConsoleEFechar() {
        tela.close();
        Assertions.assertThat(tela.problemas()).as("CSP e console").isEmpty();
    }

    @Test
    void usuarios() {
        String marca = Cenario.unico("nav");
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        cenario.usuario(marca + "a", perfil);
        cenario.usuario(marca + "b", perfil);
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(marca);
        assertThat(tela.linhas()).hasCount(2);
        registros = List.of(marca + "a", marca + "b");

        validacaoFicaDentroDoModal("cadastroUsuarioModal", "login");
        reabreComOutroRegistro("cadastroUsuarioModal", "login");
        reabreComOutroRegistro("visualizarUsuarioModal", null);

        String novoNome = "Nome " + marca + "a alterado";
        tela.abrirModal("lista:tabela:0:alterar", "cadastroUsuarioModal");
        tela.id("cadastroUsuarioModalForm:nome").fill(novoNome);
        salvar("cadastroUsuarioModal");
        assertThat(tela.linhas().first()).containsText(novoNome);
    }

    @Test
    void painelDePerfisAbreEFechaDentroDoCadastroDeUsuario() {
        String marca = Cenario.unico("pnl");
        cenario.usuario(marca, cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(marca);
        String painel = "cadastroUsuarioModalForm:perfis_panel";

        for (int vez = 0; vez < 2; vez++) {
            tela.abrirModal("lista:tabela:0:alterar", "cadastroUsuarioModal");
            assertThat(tela.id(painel)).isHidden();
            tela.id("cadastroUsuarioModalForm:perfis").click();
            assertThat(tela.id(painel)).isVisible();
            tela.pagina().keyboard().press("Escape");
            assertThat(tela.id(painel)).isHidden();
            assertThat(tela.id("cadastroUsuarioModal")).isVisible();
            tela.fechar("cadastroUsuarioModal", FormaDeFechar.BOTAO);
        }
    }

    @Test
    void perfis() {
        String marca = Cenario.unico("nav");
        cenario.perfilChamado(marca + "a", CodigoPermissao.INICIO_VISUALIZAR);
        cenario.perfilChamado(marca + "b", CodigoPermissao.PRODUTO_VISUALIZAR);
        tela.abrir("/app/perfis.xhtml");
        tela.pesquisar(marca);
        assertThat(tela.linhas()).hasCount(2);
        registros = List.of(marca + "a", marca + "b");

        validacaoFicaDentroDoModal("cadastroPerfilModal", "nome");
        reabreComOutroRegistro("cadastroPerfilModal", "nome");
        reabreComOutroRegistro("visualizarPerfilModal", null);

        String novoNome = marca + "a-alterado";
        tela.abrirModal("lista:tabela:0:alterar", "cadastroPerfilModal");
        tela.id("cadastroPerfilModalForm:nome").fill(novoNome);
        salvar("cadastroPerfilModal");
        assertThat(tela.linhas().first()).containsText(novoNome);
    }

    @Test
    void produtos() {
        tela.abrir("/app/produtos.xhtml");
        assertThat(tela.linhas().nth(1)).isVisible();
        registros = List.of(tela.primeiraCelula(0), tela.primeiraCelula(1));

        validacaoFicaDentroDoModal("cadastroProdutoModal", "nome");
        reabreComOutroRegistro("cadastroProdutoModal", "nome");
        reabreComOutroRegistro("visualizarProdutoModal", null);

        String nome = "Produto " + Cenario.unico("nav");
        tela.abrirModal("lista:novo", "cadastroProdutoModal");
        tela.id("cadastroProdutoModalForm:nome").fill(nome);
        tela.id("cadastroProdutoModalForm:preco_input").fill("25");
        tela.id("cadastroProdutoModalForm:quantidade_input").fill("3");
        salvar("cadastroProdutoModal");
        assertThat(tela.id("lista:tabela_data")).containsText(nome);
    }

    @Test
    void pesquisarVoltaParaAPrimeiraPagina() {
        String marca = Cenario.unico("pag");
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        for (int numero = 10; numero < 22; numero++) {
            cenario.usuario(marca + numero, perfil);
        }
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(marca);
        assertThat(tela.linhas()).hasCount(10);

        tela.pagina().locator("[id='lista:tabela'] .ui-paginator-next").first().click();
        tela.esperarAjax();
        assertThat(tela.linhas()).hasCount(2);

        tela.pesquisar(marca);
        assertThat(tela.linhas()).hasCount(10);
        assertThat(tela.linhas().first()).containsText(marca + "10");

        tela.clicar("lista:limpar");
        assertThat(tela.id("lista:texto")).hasValue("");
    }

    private void validacaoFicaDentroDoModal(String modal, String campo) {
        tela.abrirModal("lista:novo", modal);
        tela.id(modal + "Form:" + campo).fill("");
        tela.clicar(modal + "Form:salvar");
        assertThat(tela.id(modal)).isVisible();
        assertThat(tela.id(modal).locator(".ui-message-error").first()).isVisible();
        tela.fechar(modal, FormaDeFechar.ESC);
    }

    private void reabreComOutroRegistro(String modal, String campo) {
        String botao = "alterar";
        if (campo == null) {
            botao = "visualizar";
        }
        for (int vez = 0; vez < LINHAS.size(); vez++) {
            int linha = LINHAS.get(vez);
            String esperado = registros.get(linha);
            tela.abrirModal("lista:tabela:" + linha + ":" + botao, modal);
            if (campo == null) {
                assertThat(tela.id(modal)).containsText(esperado);
            } else {
                assertThat(tela.id(modal + "Form:" + campo)).hasValue(esperado);
            }
            assertThat(tela.id(modal).locator(".ui-message-error")).hasCount(0);
            assertThat(tela.id(modal).locator(".ui-messages-error")).hasCount(0);
            tela.fechar(modal, FORMAS.get(vez));
        }
    }

    private void salvar(String modal) {
        tela.clicar(modal + "Form:salvar");
        assertThat(tela.id(modal)).isHidden();
    }
}
