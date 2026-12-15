package br.com.ananias.lojabackoffice.e2e;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import com.microsoft.playwright.Locator;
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
class CadastrosEmModaisIT {

    private static final List<FormaDeFechar> FORMAS = List.of(FormaDeFechar.ESC, FormaDeFechar.X,
            FormaDeFechar.BOTAO, FormaDeFechar.ESC);
    private static final List<Integer> LINHAS = List.of(0, 1, 0, 1);
    private static final Pattern ACESSO_NEGADO = Pattern.compile(".*/acessoNegado\\.xhtml$");
    private static final List<String> ACOES_RECUSADAS = List.of("alterar", "visualizar", "excluir");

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

    @Test
    void incluiUsuarioPeloModal() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        String login = Cenario.unico("modal");
        tela.abrir("/app/usuarios.xhtml");

        tela.abrirModal("lista:novo", "cadastroUsuarioModal");
        tela.id("cadastroUsuarioModalForm:login").fill(login);
        tela.id("cadastroUsuarioModalForm:nome").fill("Incluído pelo modal");
        escolherPerfil(perfil);
        tela.id("cadastroUsuarioModalForm:senha").fill("Modal1234");
        tela.id("cadastroUsuarioModalForm:confirmacao").fill("Modal1234");
        salvar("cadastroUsuarioModal");

        assertThat(tela.pagina().locator(".ui-growl")).containsText("Usuário incluído");
        Assertions.assertThat(cenario.existeUsuario(login)).isTrue();
    }

    @Test
    void validacaoEConflitoDeVersaoFicamNoModal() {
        Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(alvo.getLogin());
        tela.abrirModal("lista:tabela:0:alterar", "cadastroUsuarioModal");
        tela.id("cadastroUsuarioModalForm:nome").fill("Novo nome");
        tela.id("cadastroUsuarioModalForm:senha").fill("fraca");
        tela.id("cadastroUsuarioModalForm:confirmacao").fill("fraca");

        tela.clicar("cadastroUsuarioModalForm:salvar");
        assertThat(tela.id("cadastroUsuarioModal")).isVisible();
        assertThat(tela.id("cadastroUsuarioModal")).containsText("8 caracteres");

        cenario.renomear(alvo, "Mudado por outra pessoa");
        tela.id("cadastroUsuarioModalForm:senha").fill("");
        tela.id("cadastroUsuarioModalForm:confirmacao").fill("");
        tela.clicar("cadastroUsuarioModalForm:salvar");

        assertThat(tela.id("cadastroUsuarioModal")).isVisible();
        assertThat(tela.id("cadastroUsuarioModal")).containsText("alterado por outra pessoa");
        Assertions.assertThat(cenario.recarregar(alvo).getNome()).isEqualTo("Mudado por outra pessoa");
    }

    @Test
    void semConcessaoSobreOUsuarioOServidorRecusaMesmoComOBotaoNaTela() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_ALTERAR, CodigoPermissao.USUARIO_EXCLUIR));
        trocarDeUsuario(operador);
        Usuario salvo = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(salvo.getLogin());
        tela.abrirModal("lista:tabela:0:alterar", "cadastroUsuarioModal");
        String nome = salvo.getNome();

        cenario.trocarPerfis(salvo, cenario.perfilAdministrador());
        tela.id("cadastroUsuarioModalForm:nome").fill("Rebaixado");
        tela.clicar("cadastroUsuarioModalForm:salvar");

        assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
        Assertions.assertThat(cenario.recarregar(salvo).getNome()).isEqualTo(nome);
        for (String acao : ACOES_RECUSADAS) {
            Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
            tela.abrir("/app/usuarios.xhtml");
            tela.pesquisar(alvo.getLogin());
            cenario.trocarPerfis(alvo, cenario.perfilAdministrador());

            acionar(acao);

            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
            Assertions.assertThat(cenario.existeUsuario(alvo.getLogin())).as(acao).isTrue();
            Assertions.assertThat(cenario.recarregar(alvo).getPerfis()).as(acao)
                    .extracting(Perfil::isAdministrador).containsExactly(true);
        }
    }

    @Test
    void semConcessaoSobreOPerfilOServidorRecusaMesmoComOBotaoNaTela() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_VISUALIZAR,
                CodigoPermissao.PERFIL_ALTERAR, CodigoPermissao.PERFIL_EXCLUIR, CodigoPermissao.PRODUTO_VISUALIZAR));
        trocarDeUsuario(operador);
        Perfil salvo = cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR);
        tela.abrir("/app/perfis.xhtml");
        tela.pesquisar(salvo.getNome());
        tela.abrirModal("lista:tabela:0:alterar", "cadastroPerfilModal");

        cenario.tornarAdministrador(salvo);
        tela.id("cadastroPerfilModalForm:nome").fill("Rebaixado");
        tela.clicar("cadastroPerfilModalForm:salvar");

        assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
        Assertions.assertThat(cenario.recarregar(salvo).getNome()).isEqualTo(salvo.getNome());
        for (String acao : ACOES_RECUSADAS) {
            Perfil alvo = cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR);
            tela.abrir("/app/perfis.xhtml");
            tela.pesquisar(alvo.getNome());
            cenario.tornarAdministrador(alvo);

            acionar(acao);

            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
            Assertions.assertThat(cenario.existePerfil(alvo.getId())).as(acao).isTrue();
            Assertions.assertThat(cenario.recarregar(alvo).isAdministrador()).as(acao).isTrue();
        }
    }

    private void trocarDeUsuario(Usuario usuario) {
        tela.sair();
        tela.entrar(usuario.getLogin(), Cenario.SENHA);
    }

    private void acionar(String acao) {
        tela.pagina().waitForNavigation(() -> {
            tela.id("lista:tabela:0:" + acao).click();
            if ("excluir".equals(acao)) {
                tela.pagina().locator(".ui-confirmdialog-yes").click();
            }
        });
    }

    private void escolherPerfil(Perfil perfil) {
        tela.id("cadastroUsuarioModalForm:perfis").click();
        Locator.LocatorOptions comONome = new Locator.LocatorOptions().setHasText(perfil.getNome());
        Locator painel = tela.id("cadastroUsuarioModalForm:perfis_panel");
        painel.locator("li", comONome).locator(".ui-chkbox-box").click();
        painel.locator(".ui-selectcheckboxmenu-close").click();
        assertThat(painel).isHidden();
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
