package br.com.ananias.lojabackoffice.e2e;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import com.microsoft.playwright.Response;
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
class PermissoesNoNavegadorIT {

    private static final Pattern ACESSO_NEGADO = Pattern.compile(".*/acessoNegado\\.xhtml$");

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

    @Test
    void administradorVeTodoOMenuEAbreTodaPagina() {
        tela.entrar(ADMIN, SENHA_ADMIN);

        List<String> paginas = List.of("/app/inicio.xhtml", "/app/produtos.xhtml", "/app/usuarios.xhtml",
                "/app/perfis.xhtml", "/app/administracao/usuariosLogados.xhtml", "/app/aparencia.xhtml",
                "/app/alterarSenha.xhtml");
        for (String caminho : paginas) {
            assertThat(tela.linkDoMenu(caminho)).hasCount(1);
        }
        for (String caminho : paginas) {
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(Pattern.compile(".*" + caminho.replace(".", "\\.") + "$"));
        }
        tela.abrir("/login.xhtml");
        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/app/inicio\\.xhtml$"));
    }

    @Test
    void usuarioSoVeEAbreOQueOPerfilPermite() {
        Usuario vendedor = cenario.usuario(cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR));
        tela.entrar(vendedor.getLogin(), Cenario.SENHA);

        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/app/produtos\\.xhtml$"));
        assertThat(tela.id("lista:tabela_data")).containsText("Teclado mecânico");
        assertThat(tela.linkDoMenu("/app/alterarSenha.xhtml")).hasCount(1);
        for (String caminho : List.of("/app/inicio.xhtml", "/app/usuarios.xhtml", "/app/perfis.xhtml",
                "/app/administracao/usuariosLogados.xhtml", "/app/aparencia.xhtml")) {
            assertThat(tela.linkDoMenu(caminho)).hasCount(0);
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
            assertThat(tela.pagina().locator("h1")).hasText("Acesso negado");
        }
        for (String caminho : List.of("/actuator/info", "/naoexiste")) {
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
        }
        tela.abrir("/app/alterarSenha.xhtml");
        assertThat(tela.pagina()).hasURL(Pattern.compile(".*/app/alterarSenha\\.xhtml$"));
    }

    @Test
    void listagemExigeVisualizar() {
        Usuario semVisualizar = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        tela.entrar(semVisualizar.getLogin(), Cenario.SENHA);

        for (String caminho : List.of("/app/usuarios.xhtml", "/app/perfis.xhtml", "/app/produtos.xhtml")) {
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
        }
    }

    @Test
    void incluirEAlterarSaoPermissoesSeparadas() {
        Usuario soAltera = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_ALTERAR));
        tela.entrar(soAltera.getLogin(), Cenario.SENHA);
        tela.abrir("/app/usuarios.xhtml");
        tela.pesquisar(soAltera.getLogin());

        assertThat(tela.id("lista:novo")).hasCount(0);
        assertThat(tela.id("lista:tabela:0:alterar")).hasCount(1);
        assertThat(tela.id("lista:tabela:0:excluir")).hasCount(0);
        tela.abrirModal("lista:tabela:0:alterar", "cadastroUsuarioModal");
        assertThat(tela.id("cadastroUsuarioModalForm:login")).hasValue(soAltera.getLogin());
        tela.fechar("cadastroUsuarioModal", FormaDeFechar.BOTAO);
    }

    @Test
    void paginasAntigasTemplatesEFragmentosNaoAbremPelaUrl() {
        tela.entrar(ADMIN, SENHA_ADMIN);

        for (String caminho : List.of("/app/usuario/listar.xhtml", "/app/usuario/cadastro.xhtml",
                "/app/usuario/visualizar.xhtml?id=1", "/app/perfil/listar.xhtml", "/app/perfil/cadastro.xhtml?id=1",
                "/app/perfil/visualizar.xhtml?id=1", "/app/senha.xhtml", "/app/administracao/sessoes.xhtml",
                "/erro.xhtml", "/fragmentos/modal.xhtml", "/template/layout.xhtml",
                "/template/templatePaginaBackoffice.xhtml", "/template/templateModalBackoffice.xhtml",
                "/fragmentos/usuario/cadastroUsuarioModal.xhtml", "/fragmentos/usuario/visualizarUsuarioModal.xhtml",
                "/fragmentos/perfil/cadastroPerfilModal.xhtml", "/fragmentos/produto/cadastroProdutoModal.xhtml")) {
            tela.abrir(caminho);
            assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);
            Assertions.assertThat(tela.pagina().content()).as(caminho)
                    .doesNotContain("ui:decorate", "ui:composition", "ui:insert");
        }
        for (String caminho : List.of("/WEB-INF/x.xhtml", "/META-INF/faces-config.xml", "/faces/app/inicio.xhtml",
                "/app/inicio.jsf", "/resources/app/backoffice.js")) {
            tela.abrirEsperandoErro(caminho);
            Assertions.assertThat(tela.pagina().content()).as(caminho)
                    .doesNotContain("ui:composition", "ui:insert", "<faces-config");
        }
    }

    @Test
    void cabecalhosDeSegurancaEPaginaDeErroSemDetalhes() {
        tela.entrar(ADMIN, SENHA_ADMIN);

        for (String caminho : List.of("/app/inicio.xhtml", "/login.xhtml", "/acessoNegado.xhtml",
                "/jakarta.faces.resource/naoexiste.js.xhtml", "/actuator/naoexiste")) {
            Response resposta = tela.abrirEsperandoErro(caminho);
            String politica = resposta.headerValue("content-security-policy");
            Assertions.assertThat(politica).as(caminho).contains("script-src 'self'", "frame-ancestors 'self'",
                    "object-src 'none'").doesNotContain("unsafe-eval");
            Assertions.assertThat(politica.replaceAll("style-src[^;]*;", "")).as(caminho)
                    .doesNotContain("unsafe-inline");
            Assertions.assertThat(resposta.headerValue("x-frame-options")).as(caminho).isEqualTo("SAMEORIGIN");
            Assertions.assertThat(resposta.headerValue("x-content-type-options")).as(caminho).isEqualTo("nosniff");
            Assertions.assertThat(resposta.headerValue("referrer-policy")).as(caminho)
                    .isEqualTo("strict-origin-when-cross-origin");
            Assertions.assertThat(resposta.headerValue("permissions-policy")).as(caminho).isNotBlank();
        }

        Response naoEncontrada = tela.abrirEsperandoErro("/actuator/naoexiste");
        Assertions.assertThat(naoEncontrada.status()).isEqualTo(404);
        assertThat(tela.pagina().locator("h1")).hasText("Página não encontrada");
        Assertions.assertThat(tela.pagina().content()).doesNotContain("Exception", "at br.com");
    }

    @Test
    void monitoramentoExigePermissaoPropria() {
        tela.abrir("/actuator/health");
        Assertions.assertThat(tela.pagina().content()).contains("UP").doesNotContain("components", "PostgreSQL");

        Usuario semMonitoramento = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        tela.entrar(semMonitoramento.getLogin(), Cenario.SENHA);
        tela.abrir("/actuator/health");
        Assertions.assertThat(tela.pagina().content()).doesNotContain("components");
        tela.abrir("/actuator/info");
        assertThat(tela.pagina()).hasURL(ACESSO_NEGADO);

        Usuario comMonitoramento = cenario.usuario(cenario.perfil(CodigoPermissao.MONITORAMENTO_VISUALIZAR));
        try (TelaDoBackoffice monitor = new TelaDoBackoffice(NavegadorChromium.abrir(), porta)) {
            monitor.entrar(comMonitoramento.getLogin(), Cenario.SENHA);
            monitor.abrir("/actuator/health");
            Assertions.assertThat(monitor.pagina().content()).contains("components", "PostgreSQL");
            Response info = monitor.abrir("/actuator/info");
            Assertions.assertThat(info.status()).isEqualTo(200);
            Assertions.assertThat(monitor.problemas()).as("CSP e console").isEmpty();
        }
    }
}
