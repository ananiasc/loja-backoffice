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

import static br.com.ananias.lojabackoffice.TesteDeIntegracao.ADMIN;
import static br.com.ananias.lojabackoffice.TesteDeIntegracao.SENHA_ADMIN;
import static org.assertj.core.api.Assertions.assertThat;

@TesteDeIntegracao
class CadastrosEmModaisHttpTest {

    private static final String USUARIOS = "/app/usuarios.xhtml";
    private static final String PERFIS = "/app/perfis.xhtml";
    private static final String ACESSO_NEGADO = "<redirect url=\"/acessoNegado.xhtml\"";
    private static final String FORMULARIO_DE_USUARIO = "cadastroUsuarioModalForm:login";
    private static final String FORMULARIO_DE_PERFIL = "cadastroPerfilModalForm:nome";
    private static final String VALIDACAO_FALHOU = "{&#34;validationFailed&#34;:true}";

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
    void paginasAntigasEFragmentosNaoAbremPelaUrl() {
        List<String> caminhos = List.of("/app/usuario/listar.xhtml", "/app/usuario/cadastro.xhtml",
                "/app/usuario/visualizar.xhtml?id=1", "/app/perfil/listar.xhtml", "/app/perfil/cadastro.xhtml?id=1",
                "/app/perfil/visualizar.xhtml?id=1", "/app/senha.xhtml", "/app/administracao/sessoes.xhtml",
                "/erro.xhtml", "/fragmentos/modal.xhtml", "/template/layout.xhtml",
                "/template/templateModalBackoffice.xhtml", "/fragmentos/usuario/cadastroUsuarioModal.xhtml",
                "/fragmentos/usuario/visualizarUsuarioModal.xhtml", "/fragmentos/perfil/cadastroPerfilModal.xhtml",
                "/fragmentos/produto/cadastroProdutoModal.xhtml");
        assertThat(Navegador.destino(navegador.abrir("/template/templateModalBackoffice.xhtml"))).isEqualTo("/login.xhtml");

        navegador.entrar(ADMIN, SENHA_ADMIN);

        for (String caminho : caminhos) {
            HttpResponse<String> resposta = navegador.abrir(caminho);
            assertThat(Navegador.destino(resposta)).as(caminho).isEqualTo("/acessoNegado.xhtml");
            assertThat(resposta.body()).as(caminho).doesNotContain("ui:decorate", "ui:composition");
        }
        assertThat(navegador.abrir(USUARIOS).statusCode()).isEqualTo(200);
        assertThat(navegador.abrir(PERFIS).statusCode()).isEqualTo(200);
    }

    @Test
    void listagemExigeVisualizarEBotoesSeguemAsPermissoes() {
        Usuario semVisualizar = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        navegador.entrar(semVisualizar.getLogin(), Cenario.SENHA);
        assertThat(Navegador.destino(navegador.abrir(USUARIOS))).isEqualTo("/acessoNegado.xhtml");
        assertThat(Navegador.destino(navegador.abrir(PERFIS))).isEqualTo("/acessoNegado.xhtml");

        Navegador leitor = new Navegador(porta);
        Usuario soVisualiza = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        leitor.entrar(soVisualiza.getLogin(), Cenario.SENHA);
        String pagina = leitor.abrir(USUARIOS).body();

        assertThat(pagina).contains(":visualizar").doesNotContain("lista:novo", ":alterar", ":excluir");
    }

    @Test
    void semPermissaoAsAcoesForjadasNaoMudamNada() {
        Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        Usuario leitor = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        Long versao = cenario.recarregar(alvo).getVersao();
        String forjado = Cenario.unico("forjado");
        navegador.entrar(leitor.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir(USUARIOS).body();
        filtrar(naLista(USUARIOS, pagina), alvo.getLogin());

        HttpResponse<String> visualizar = executar(naLista(USUARIOS, pagina), "lista:tabela:0:visualizar");
        HttpResponse<String> alterar = executar(naLista(USUARIOS, pagina), "lista:tabela:0:alterar");
        HttpResponse<String> novo = executar(naLista(USUARIOS, pagina), "lista:novo");
        HttpResponse<String> excluir = executar(naLista(USUARIOS, pagina), "lista:tabela:0:excluir");
        HttpResponse<String> salvar = navegador.executar(AcaoAjax.em(USUARIOS)
                .botao("cadastroUsuarioModalForm", "cadastroUsuarioModalForm:salvar")
                .campo(FORMULARIO_DE_USUARIO, forjado)
                .campo("cadastroUsuarioModalForm:nome", "Forjado")
                .campo("cadastroUsuarioModalForm:senha", "Forjado123")
                .campo("cadastroUsuarioModalForm:confirmacao", "Forjado123")
                .daPagina(pagina));

        assertThat(visualizar.body()).contains(alvo.getLogin());
        assertThat(alterar.body()).doesNotContain(FORMULARIO_DE_USUARIO);
        assertThat(novo.body()).doesNotContain(FORMULARIO_DE_USUARIO);
        assertThat(excluir.body()).doesNotContain("Usuário excluído");
        assertThat(salvar.body()).doesNotContain("Usuário incluído");
        assertThat(cenario.recarregar(alvo).getVersao()).isEqualTo(versao);
        assertThat(cenario.existeUsuario(forjado)).isFalse();
    }

    @Test
    void semConcessaoSobreOUsuarioOServidorRecusaMesmoComOBotaoNaTela() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_ALTERAR, CodigoPermissao.USUARIO_EXCLUIR));
        Perfil original = cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR);
        Usuario alvo = cenario.usuario(original);
        navegador.entrar(operador.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir(USUARIOS).body();
        filtrar(naLista(USUARIOS, pagina), alvo.getLogin());
        HttpResponse<String> aberto = executar(naLista(USUARIOS, pagina), "lista:tabela:0:alterar");
        assertThat(aberto.body()).contains(FORMULARIO_DE_USUARIO);

        cenario.trocarPerfis(alvo, cenario.perfilAdministrador());
        String nome = cenario.recarregar(alvo).getNome();

        HttpResponse<String> salvar = navegador.executar(AcaoAjax.em(USUARIOS)
                .botao("cadastroUsuarioModalForm", "cadastroUsuarioModalForm:salvar")
                .campo("cadastroUsuarioModalForm:nome", "Rebaixado")
                .campo("cadastroUsuarioModalForm:perfis", original.getId().toString())
                .daPagina(pagina));
        HttpResponse<String> reabrir = executar(naLista(USUARIOS, pagina), "lista:tabela:0:alterar");
        HttpResponse<String> visualizar = executar(naLista(USUARIOS, pagina), "lista:tabela:0:visualizar");
        HttpResponse<String> excluir = executar(naLista(USUARIOS, pagina), "lista:tabela:0:excluir");

        assertThat(List.of(salvar, reabrir, visualizar, excluir))
                .allSatisfy(resposta -> assertThat(resposta.body()).contains(ACESSO_NEGADO));
        Usuario depois = cenario.recarregar(alvo);
        assertThat(depois.getNome()).isEqualTo(nome);
        assertThat(depois.getPerfis()).extracting(Perfil::isAdministrador).containsExactly(true);
    }

    @Test
    void semConcessaoSobreOPerfilOServidorRecusaMesmoComOBotaoNaTela() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_VISUALIZAR,
                CodigoPermissao.PERFIL_ALTERAR, CodigoPermissao.PERFIL_EXCLUIR, CodigoPermissao.PRODUTO_VISUALIZAR));
        Perfil alvo = cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR);
        navegador.entrar(operador.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir(PERFIS).body();
        filtrar(naLista(PERFIS, pagina), alvo.getNome());
        assertThat(executar(naLista(PERFIS, pagina), "lista:tabela:0:alterar").body()).contains(FORMULARIO_DE_PERFIL);

        cenario.tornarAdministrador(alvo);

        HttpResponse<String> salvar = navegador.executar(AcaoAjax.em(PERFIS)
                .botao("cadastroPerfilModalForm", "cadastroPerfilModalForm:salvar")
                .campo(FORMULARIO_DE_PERFIL, "Rebaixado")
                .daPagina(pagina));
        HttpResponse<String> reabrir = executar(naLista(PERFIS, pagina), "lista:tabela:0:alterar");
        HttpResponse<String> visualizar = executar(naLista(PERFIS, pagina), "lista:tabela:0:visualizar");
        HttpResponse<String> excluir = executar(naLista(PERFIS, pagina), "lista:tabela:0:excluir");

        assertThat(List.of(salvar, reabrir, visualizar, excluir))
                .allSatisfy(resposta -> assertThat(resposta.body()).contains(ACESSO_NEGADO));
        Perfil depois = cenario.recarregar(alvo);
        assertThat(depois.getNome()).isEqualTo(alvo.getNome());
        assertThat(depois.isAdministrador()).isTrue();
        assertThat(cenario.existePerfil(alvo.getId())).isTrue();
    }

    @Test
    void validacaoEConflitoDeVersaoFicamNoModal() {
        Usuario operador = cenario.usuario(cenario.perfilAdministrador());
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        Usuario alvo = cenario.usuario(perfil);
        navegador.entrar(operador.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir(USUARIOS).body();
        filtrar(naLista(USUARIOS, pagina), alvo.getLogin());
        executar(naLista(USUARIOS, pagina), "lista:tabela:0:alterar");

        HttpResponse<String> senhaFraca = navegador.executar(AcaoAjax.em(USUARIOS)
                .botao("cadastroUsuarioModalForm", "cadastroUsuarioModalForm:salvar")
                .campo("cadastroUsuarioModalForm:nome", "Novo nome")
                .campo("cadastroUsuarioModalForm:perfis", perfil.getId().toString())
                .campo("cadastroUsuarioModalForm:ativo_input", "on")
                .campo("cadastroUsuarioModalForm:senha", "fraca")
                .campo("cadastroUsuarioModalForm:confirmacao", "fraca")
                .daPagina(pagina));
        assertThat(senhaFraca.body()).contains("8 caracteres", VALIDACAO_FALHOU);

        cenario.renomear(alvo, "Mudado por outra pessoa");
        HttpResponse<String> conflito = navegador.executar(AcaoAjax.em(USUARIOS)
                .botao("cadastroUsuarioModalForm", "cadastroUsuarioModalForm:salvar")
                .campo("cadastroUsuarioModalForm:nome", "Novo nome")
                .campo("cadastroUsuarioModalForm:perfis", perfil.getId().toString())
                .campo("cadastroUsuarioModalForm:ativo_input", "on")
                .daPagina(pagina));

        assertThat(conflito.body()).contains("alterado por outra pessoa", VALIDACAO_FALHOU)
                .doesNotContain("Usuário alterado");
        assertThat(cenario.recarregar(alvo).getNome()).isEqualTo("Mudado por outra pessoa");
    }

    @Test
    void incluiPeloModal() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        Usuario operador = cenario.usuario(cenario.perfilAdministrador());
        String login = Cenario.unico("modal");
        navegador.entrar(operador.getLogin(), Cenario.SENHA);
        String pagina = navegador.abrir(USUARIOS).body();
        assertThat(executar(naLista(USUARIOS, pagina), "lista:novo").body()).contains(FORMULARIO_DE_USUARIO);

        HttpResponse<String> salvar = navegador.executar(AcaoAjax.em(USUARIOS)
                .botao("cadastroUsuarioModalForm", "cadastroUsuarioModalForm:salvar")
                .campo(FORMULARIO_DE_USUARIO, login)
                .campo("cadastroUsuarioModalForm:nome", "Incluído pelo modal")
                .campo("cadastroUsuarioModalForm:perfis", perfil.getId().toString())
                .campo("cadastroUsuarioModalForm:ativo_input", "on")
                .campo("cadastroUsuarioModalForm:senha", "Modal1234")
                .campo("cadastroUsuarioModalForm:confirmacao", "Modal1234")
                .daPagina(pagina));

        assertThat(salvar.body()).contains("Usuário incluído").doesNotContain(VALIDACAO_FALHOU);
        assertThat(cenario.existeUsuario(login)).isTrue();
    }

    private void filtrar(AcaoAjax naLista, String texto) {
        navegador.executar(naLista.botao("lista", "lista:pesquisar")
                .campo("lista:texto", texto)
                .campo("lista:situacao_input", "TODOS"));
    }

    private HttpResponse<String> executar(AcaoAjax naLista, String botao) {
        return navegador.executar(naLista.botao("lista", botao));
    }

    private static AcaoAjax naLista(String caminho, String pagina) {
        return AcaoAjax.em(caminho).daPagina(pagina);
    }
}
