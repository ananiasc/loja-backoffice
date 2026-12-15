package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.support.AcaoAjax;
import br.com.ananias.lojabackoffice.support.Cenario;
import br.com.ananias.lojabackoffice.support.Navegador;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static br.com.ananias.lojabackoffice.TesteDeIntegracao.ADMIN;
import static br.com.ananias.lojabackoffice.TesteDeIntegracao.SENHA_ADMIN;
import static org.assertj.core.api.Assertions.assertThat;

@TesteDeIntegracao
class SegurancaHttpTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private Cenario cenario;

    private Navegador navegador;

    @BeforeEach
    void abrirNavegador() {
        navegador = new Navegador(porta);
    }

    @Test
    void semLoginTodaPaginaVaiParaOLogin() {
        for (String caminho : List.of("/", "/app/inicio.xhtml", "/app/produtos.xhtml", "/app/usuarios.xhtml",
                "/app/administracao/usuariosLogados.xhtml", "/actuator/info", "/qualquer/coisa.xhtml", "/naoexiste")) {
            HttpResponse<String> resposta = navegador.abrir(caminho);
            assertThat(resposta.statusCode()).as(caminho).isEqualTo(302);
            assertThat(Navegador.destino(resposta)).as(caminho).isEqualTo("/login.xhtml");
        }
    }

    @Test
    void ajaxSemLoginRecebeRedirecionamentoParcial() {
        HttpResponse<String> resposta = navegador.ajax("/app/produtos.xhtml", Map.of("x", "1"));

        assertThat(resposta.body()).contains("<partial-response><redirect url=\"/login.xhtml\"/>");
    }

    @Test
    void senhaErradaUsuarioInexistenteInativoESemPerfilRecebemAMesmaResposta() {
        Usuario inativo = cenario.inativar(
                cenario.usuario(Cenario.unico("inativo"), cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR)));
        Usuario semPerfilAtivo = cenario.usuario(cenario.perfilInativo());

        List<HttpResponse<String>> respostas = List.of(
                navegador.entrar(ADMIN, "SenhaErrada1"),
                navegador.entrar(Cenario.unico("ninguem"), "SenhaErrada1"),
                navegador.entrar(inativo.getLogin(), Cenario.SENHA),
                navegador.entrar(semPerfilAtivo.getLogin(), Cenario.SENHA));

        for (HttpResponse<String> resposta : respostas) {
            assertThat(resposta.statusCode()).isEqualTo(302);
            assertThat(Navegador.destino(resposta)).isEqualTo("/login.xhtml?erro=credenciais");
        }
        assertThat(navegador.abrir("/login.xhtml?erro=credenciais").body()).contains("Usuário ou senha inválidos.");
    }

    @Test
    void loginSemTokenCsrfNaoEntra() {
        navegador.abrir("/login.xhtml");
        HttpResponse<String> resposta = navegador.postar("/login.xhtml", Map.of("usuario", ADMIN, "senha", SENHA_ADMIN));

        assertThat(Navegador.destino(resposta)).isEqualTo("/login.xhtml?expirou=1");
        assertThat(Navegador.destino(navegador.abrir("/app/inicio.xhtml"))).isEqualTo("/login.xhtml");
    }

    @Test
    void administradorEntraEVeTodoOMenu() {
        HttpResponse<String> inicio = navegador.entrarESeguir(ADMIN, SENHA_ADMIN);

        assertThat(inicio.uri().getPath()).isEqualTo("/app/inicio.xhtml");
        assertThat(inicio.body()).contains("Administrador", "Produtos", "Usuários", "Perfis", "Usuários logados",
                "Aparência", "Alterar senha");
        for (String caminho : List.of("/app/produtos.xhtml", "/app/usuarios.xhtml", "/app/perfis.xhtml",
                "/app/administracao/usuariosLogados.xhtml", "/app/aparencia.xhtml", "/app/alterarSenha.xhtml")) {
            assertThat(navegador.abrir(caminho).statusCode()).as(caminho).isEqualTo(200);
        }
        assertThat(navegador.abrir("/login.xhtml").statusCode()).isEqualTo(302);
    }

    @Test
    void usuarioSoVeEAcessaOQueOPerfilPermite() {
        Usuario vendedor = cenario.usuario(cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR));

        HttpResponse<String> entrada = navegador.entrarESeguir(vendedor.getLogin(), Cenario.SENHA);

        assertThat(entrada.uri().getPath()).isEqualTo("/app/produtos.xhtml");
        assertThat(entrada.body()).contains("Teclado mecânico").doesNotContain("Novo produto", "Usuários logados",
                "/app/usuarios.xhtml", "/app/perfis.xhtml", "/app/aparencia.xhtml");
        for (String caminho : List.of("/app/inicio.xhtml", "/app/usuarios.xhtml", "/app/perfis.xhtml",
                "/app/administracao/usuariosLogados.xhtml", "/app/aparencia.xhtml",
                "/actuator/info", "/naoexiste")) {
            HttpResponse<String> resposta = navegador.abrir(caminho);
            assertThat(Navegador.destino(resposta)).as(caminho).isEqualTo("/acessoNegado.xhtml");
        }
        assertThat(navegador.abrir("/app/alterarSenha.xhtml").statusCode()).isEqualTo(200);
        assertThat(navegador.seguir("/acessoNegado.xhtml").body()).contains("Acesso negado");
    }

    @Test
    void incluirEAlterarSaoPermissoesSeparadas() {
        Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        Usuario soAltera = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_ALTERAR));
        navegador.entrar(soAltera.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir("/app/usuarios.xhtml").body();

        HttpResponse<String> novo = navegador.executar(AcaoAjax.em("/app/usuarios.xhtml")
                .botao("lista", "lista:novo").daPagina(pagina));

        assertThat(pagina).doesNotContain("Novo usuário").contains(":alterar");
        assertThat(novo.body()).doesNotContain("cadastroUsuarioModalForm:login");
        assertThat(alvo.getId()).isNotNull();
    }

    @Test
    void pastasDeFragmentosNaoAbremPelaUrl() {
        assertThat(Navegador.destino(navegador.abrir("/template/templatePaginaBackoffice.xhtml"))).isEqualTo("/login.xhtml");
        navegador.entrar(ADMIN, SENHA_ADMIN);
        for (String caminho : List.of("/template/templatePaginaBackoffice.xhtml", "/resources/app/backoffice.js",
                "/WEB-INF/x.xhtml", "/META-INF/faces-config.xml", "/faces/app/inicio.xhtml", "/app/inicio.jsf")) {
            HttpResponse<String> resposta = navegador.abrir(caminho);
            assertThat(resposta.statusCode()).as(caminho).isIn(302, 404);
            assertThat(resposta.body()).as(caminho).doesNotContain("ui:insert", "<ui:composition");
        }
    }

    @Test
    void logoutSoPorPostComCsrf() {
        HttpResponse<String> inicio = navegador.entrarESeguir(ADMIN, SENHA_ADMIN);
        String token = Navegador.csrf(inicio.body());

        navegador.abrir("/logout");
        assertThat(navegador.abrir("/app/inicio.xhtml").statusCode()).isEqualTo(200);

        navegador.postar("/logout", Map.of());
        assertThat(navegador.abrir("/app/inicio.xhtml").statusCode()).isEqualTo(200);

        HttpResponse<String> saida = navegador.postar("/logout", Map.of("_csrf", token));
        assertThat(Navegador.destino(saida)).isEqualTo("/login.xhtml?saiu=1");
        assertThat(saida.headers().allValues("Set-Cookie")).anyMatch(cookie -> cookie.startsWith("LOJA_BO_SESSAO=;")
                && (cookie.contains("Max-Age=0") || cookie.contains("Expires=Thu, 01 Jan 1970")));
        assertThat(Navegador.destino(navegador.abrir("/app/inicio.xhtml"))).startsWith("/login.xhtml");
    }

    @Test
    void cookieDaSessaoEHttpOnlyESameSite() {
        HttpResponse<String> resposta = navegador.abrir("/login.xhtml");

        assertThat(resposta.headers().allValues("Set-Cookie")).anyMatch(cookie -> cookie.startsWith("LOJA_BO_SESSAO=")
                && cookie.contains("HttpOnly") && cookie.contains("SameSite=Lax"));
    }

    @Test
    void loginTrocaOIdDaSessao() {
        String antes = cookieDaSessao(navegador.abrir("/login.xhtml"));
        assertThat(antes).isNotEmpty();
        HttpResponse<String> entrada = navegador.entrar(ADMIN, SENHA_ADMIN);
        String depois = entrada.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("LOJA_BO_SESSAO=")).findFirst().orElseThrow();

        assertThat(depois).isNotEqualTo(antes);
    }

    @Test
    void novoLoginEncerraASessaoAnterior() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Navegador outro = new Navegador(porta);

        navegador.entrar(usuario.getLogin(), Cenario.SENHA);
        assertThat(navegador.abrir("/app/inicio.xhtml").statusCode()).isEqualTo(200);
        outro.entrar(usuario.getLogin(), Cenario.SENHA);

        assertThat(Navegador.destino(navegador.abrir("/app/inicio.xhtml"))).isEqualTo("/login.xhtml?encerrada=1");
        assertThat(outro.abrir("/app/inicio.xhtml").statusCode()).isEqualTo(200);
    }

    @Test
    void cabecalhosDeSegurancaEmPaginaLoginErroE404() {
        navegador.entrar(ADMIN, SENHA_ADMIN);
        for (String caminho : List.of("/app/inicio.xhtml", "/login.xhtml", "/acessoNegado.xhtml",
                "/jakarta.faces.resource/naoexiste.js.xhtml", "/naoexiste", "/actuator/naoexiste")) {
            HttpResponse<String> resposta = navegador.abrir(caminho);
            List<String> politicas = resposta.headers().allValues("Content-Security-Policy");
            assertThat(politicas).as(caminho).hasSize(1);
            assertThat(politicas.getFirst()).as(caminho).contains("script-src 'self'", "frame-ancestors 'self'",
                    "object-src 'none'").doesNotContain("unsafe-eval");
            assertThat(politicas.getFirst().replaceAll("style-src[^;]*;", "")).doesNotContain("unsafe-inline");
            assertThat(resposta.headers().firstValue("X-Frame-Options")).as(caminho).hasValue("SAMEORIGIN");
            assertThat(resposta.headers().firstValue("X-Content-Type-Options")).as(caminho).hasValue("nosniff");
            assertThat(resposta.headers().firstValue("Referrer-Policy")).as(caminho)
                    .hasValue("strict-origin-when-cross-origin");
            assertThat(resposta.headers().firstValue("Permissions-Policy")).as(caminho).isPresent();
        }
        assertThat(navegador.abrir("/jakarta.faces.resource/naoexiste.js.xhtml").statusCode()).isEqualTo(404);
        assertThat(navegador.abrir("/actuator/naoexiste").statusCode()).isEqualTo(404);
    }

    @Test
    void paginaDeErroNaoMostraDetalhes() {
        navegador.entrar(ADMIN, SENHA_ADMIN);
        HttpResponse<String> resposta = navegador.abrir("/actuator/naoexiste");

        assertThat(resposta.statusCode()).isEqualTo(404);
        assertThat(resposta.body()).contains("Página não encontrada").doesNotContain("Exception", "at br.com");
    }

    @Test
    void monitoramentoExigePermissaoPropria() {
        HttpResponse<String> anonimo = navegador.abrir("/actuator/health");
        assertThat(anonimo.statusCode()).isEqualTo(200);
        assertThat(anonimo.body()).contains("UP").doesNotContain("components", "PostgreSQL");

        Usuario semMonitoramento = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        navegador.entrar(semMonitoramento.getLogin(), Cenario.SENHA);
        assertThat(navegador.abrir("/actuator/health").body()).doesNotContain("components");
        assertThat(Navegador.destino(navegador.abrir("/actuator/info"))).isEqualTo("/acessoNegado.xhtml");

        Navegador monitor = new Navegador(porta);
        Usuario comMonitoramento = cenario.usuario(cenario.perfil(CodigoPermissao.MONITORAMENTO_VISUALIZAR));
        monitor.entrar(comMonitoramento.getLogin(), Cenario.SENHA);
        assertThat(monitor.abrir("/actuator/health").body()).contains("components", "PostgreSQL");
        assertThat(monitor.abrir("/actuator/info").statusCode()).isEqualTo(200);
    }

    @Test
    void postagemJsfDispensaCsrfMasExigeLoginEPermissao() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.APARENCIA_ALTERAR));
        navegador.entrar(usuario.getLogin(), Cenario.SENHA);

        HttpResponse<String> resposta = navegador.executar(AcaoAjax.em("/app/aparencia.xhtml")
                .botao("aparencia", "aparencia:aplicar")
                .campo("aparencia:tema_input", "saga-blue"));

        assertThat(resposta.statusCode()).isEqualTo(200);
        assertThat(resposta.body()).contains("<redirect url=\"/app/aparencia.xhtml\"");
        assertThat(navegador.abrir("/app/aparencia.xhtml").body()).contains("primefaces-saga-blue");
    }

    @Test
    void limitaTentativasPorUsuario() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        Usuario usuario = cenario.usuario(perfil);
        for (int tentativa = 0; tentativa < SegurancaConst.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            assertThat(Navegador.destino(navegador.entrar(usuario.getLogin(), "SenhaErrada1")))
                    .isEqualTo("/login.xhtml?erro=credenciais");
        }

        HttpResponse<String> bloqueado = navegador.entrar(usuario.getLogin(), Cenario.SENHA);

        assertThat(Navegador.destino(bloqueado)).isEqualTo("/login.xhtml?erro=credenciais");
        assertThat(navegador.abrir("/login.xhtml?erro=credenciais").body()).contains("Usuário ou senha inválidos.");
        assertThat(Navegador.destino(new Navegador(porta).entrar(ADMIN, SENHA_ADMIN))).isEqualTo("/app/inicio.xhtml");
    }

    private static String cookieDaSessao(HttpResponse<String> resposta) {
        return resposta.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith("LOJA_BO_SESSAO=")).findFirst().orElse("");
    }
}
