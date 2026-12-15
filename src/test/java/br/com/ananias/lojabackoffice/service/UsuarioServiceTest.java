package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class UsuarioServiceTest {

    @Autowired
    private UsuarioService servico;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private Cenario cenario;

    @Autowired
    private SessionRegistry registro;

    @Autowired
    private PasswordEncoder codificador;

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void primeiroAdministradorFoiCriadoNaSubidaComBcrypt12() {
        Usuario admin = cenario.recarregar(usuarios.findByLogin(TesteDeIntegracao.ADMIN).orElseThrow());

        assertThat(admin.getSenha()).startsWith("$2a$12$");
        assertThat(codificador.matches(TesteDeIntegracao.SENHA_ADMIN, admin.getSenha())).isTrue();
        assertThat(admin.getPerfis()).extracting(Perfil::isAdministrador).containsExactly(true);
    }

    @Test
    void incluiComValidacoesDeLoginNomeESenha() {
        cenario.comoAdministrador();
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);

        assertThatThrownBy(() -> servico.incluir(comSenha(form("Joao.Silva", perfil), "curta1")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("8 caracteres");
        assertThatThrownBy(() -> servico.incluir(comSenha(form("joao", perfil), "somenteletras")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("letra e número");
        assertThatThrownBy(() -> servico.incluir(form("jo\u0000ao", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("login");
        assertThatThrownBy(() -> servico.incluir(comNome(form("joao2", perfil), "Jo\u0007ão")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("controle");
        assertThatThrownBy(() -> servico.incluir(comNome(form("joao3", perfil), "x".repeat(121))))
                .isInstanceOf(NegocioException.class).hasMessageContaining("120");
        UsuarioForm semPerfil = form(Cenario.unico("sem"));
        assertThatThrownBy(() -> servico.incluir(semPerfil))
                .isInstanceOf(NegocioException.class).hasMessageContaining("perfil");

        String login = Cenario.unico("Maria.");
        Long id = servico.incluir(comNome(form(login, perfil), "  Maria  "));

        Usuario salvo = usuarios.findById(id).orElseThrow();
        assertThat(salvo.getLogin()).isEqualTo(login.toLowerCase());
        assertThat(salvo.getNome()).isEqualTo("Maria");
        assertThat(salvo.getSenha()).startsWith("$2a$12$");
        assertThat(salvo.getUsuarioInclusao()).isEqualTo(usuarios.findByLogin(TesteDeIntegracao.ADMIN).orElseThrow().getId());
        assertThatThrownBy(() -> servico.incluir(form(login.toUpperCase(), perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Já existe");
    }

    @Test
    void exigeAPermissaoNoServidor() {
        Usuario semPermissao = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        cenario.comoUsuario(semPermissao);
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);

        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("x"), perfil)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(semPermissao.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(semPermissao.getId())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void quemNaoEAdministradorNaoEscalaPermissoes() {
        Perfil gestor = cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR, CodigoPermissao.USUARIO_INCLUIR,
                CodigoPermissao.USUARIO_ALTERAR, CodigoPermissao.USUARIO_EXCLUIR, CodigoPermissao.INICIO_VISUALIZAR);
        Usuario operador = cenario.usuario(gestor);
        Usuario administrador = cenario.usuario(cenario.perfilAdministrador());
        Perfil maior = cenario.perfil(CodigoPermissao.PERFIL_ALTERAR);
        cenario.comoUsuario(operador);

        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("y"), cenario.perfilAdministrador())))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("y"), maior)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.opcoesDePerfil()).extracting(OpcaoPerfil::getId)
                .contains(gestor.getId()).doesNotContain(maior.getId(), cenario.perfilAdministrador().getId());

        Long id = servico.incluir(form(Cenario.unico("z"), gestor));
        assertThat(usuarios.findById(id)).isPresent();
    }

    @Test
    void naoInativaNemExcluiASiMesmoNemTrocaAPropriaSenhaPorAqui() {
        Usuario admin = cenario.usuario(cenario.perfilAdministrador());
        cenario.comoUsuario(admin);
        UsuarioForm form = servico.paraAlterar(admin.getId());

        form.setAtivo(false);
        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("próprio");
        form.setAtivo(true);
        form.setSenha("NovaSenha123");
        form.setConfirmacao("NovaSenha123");
        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Alterar senha");
        assertThatThrownBy(() -> servico.excluir(admin.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("próprio");
    }

    @Test
    void trocarSenhaInativarOuMudarPerfisEncerraAsSessoesDoUsuario() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        Usuario alvo = cenario.usuario(perfil);
        cenario.comoAdministrador();

        String sessao = abrirSessao(alvo);
        UsuarioForm nome = servico.paraAlterar(alvo.getId());
        nome.setNome("Outro nome");
        servico.alterar(nome);
        assertThat(registro.getSessionInformation(sessao).isExpired()).isFalse();

        UsuarioForm senha = servico.paraAlterar(alvo.getId());
        senha.setSenha("NovaSenha123");
        senha.setConfirmacao("NovaSenha123");
        servico.alterar(senha);
        assertThat(registro.getSessionInformation(sessao).isExpired()).isTrue();
        assertThat(codificador.matches("NovaSenha123", usuarios.findById(alvo.getId()).orElseThrow().getSenha())).isTrue();

        String outra = abrirSessao(alvo);
        UsuarioForm inativar = servico.paraAlterar(alvo.getId());
        inativar.setAtivo(false);
        servico.alterar(inativar);
        assertThat(registro.getSessionInformation(outra).isExpired()).isTrue();
    }

    @Test
    void versaoAntigaNaoSobrescreve() {
        Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.comoAdministrador();
        UsuarioForm primeiro = servico.paraAlterar(alvo.getId());
        UsuarioForm segundo = servico.paraAlterar(alvo.getId());
        primeiro.setNome("Primeiro");
        servico.alterar(primeiro);
        segundo.setNome("Segundo");

        assertThatThrownBy(() -> servico.alterar(segundo)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("outra pessoa");
    }

    @Test
    void excluiUsuarioSemVinculos() {
        Usuario alvo = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.comoAdministrador();

        servico.excluir(alvo.getId());

        assertThat(usuarios.findById(alvo.getId())).isEmpty();
    }

    @Test
    void listaComFiltroSemInterpretarCuringas() {
        String marca = "filtro" + UUID.randomUUID().toString().substring(0, 6);
        cenario.usuario(marca + "a", cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.inativar(cenario.usuario(marca + "b", cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR)));
        cenario.comoAdministrador();

        assertThat(listar(marca, "TODOS")).extracting(UsuarioListaDTO::getLogin)
                .containsExactlyInAnyOrder(marca + "a", marca + "b");
        assertThat(servico.buscaPaginada(filtro(marca, "TODOS")).getTotalElements()).isEqualTo(2);
        assertThat(listar(marca, "ATIVOS")).extracting(UsuarioListaDTO::getLogin).containsExactly(marca + "a");
        assertThat(listar(marca, "INATIVOS")).extracting(UsuarioListaDTO::getLogin).containsExactly(marca + "b");
        assertThat(listar("%", "TODOS")).isEmpty();
        assertThatThrownBy(() -> listar("a\u0000", "TODOS")).isInstanceOf(NegocioException.class);
        UsuarioFiltroDTO decrescente = filtro(marca, "TODOS");
        decrescente.prepararPaginacao(0, 1);
        decrescente.prepararFiltros(Map.of("login",
                SortMeta.builder().field("login").order(SortOrder.DESCENDING).build()), null);
        assertThat(servico.buscaPaginada(decrescente)).extracting(UsuarioListaDTO::getLogin)
                .containsExactly(marca + "b");
        UsuarioFiltroDTO segundaPagina = filtro(marca, "TODOS");
        segundaPagina.prepararPaginacao(1, 1);
        assertThat(servico.buscaPaginada(segundaPagina)).extracting(UsuarioListaDTO::getLogin)
                .containsExactly(marca + "b");
    }

    @Test
    void quemNaoEAdministradorNaoVeUsuarioAcimaDasSuasPermissoes() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_INCLUIR));
        Usuario administrador = cenario.usuario(cenario.perfilAdministrador());
        Usuario acima = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_EXCLUIR));
        cenario.comoUsuario(operador);

        assertThat(listar(null, "TODOS")).extracting(UsuarioListaDTO::getId)
                .contains(operador.getId()).doesNotContain(administrador.getId(), acima.getId());
        assertThat(servico.buscaPaginada(filtro(null, "TODOS")).getTotalElements())
                .isEqualTo(listar(null, "TODOS").size());
        assertThatThrownBy(() -> servico.detalhar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.perfisFixos(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.paraIncluir().isInclusao()).isTrue();
    }

    private String abrirSessao(Usuario usuario) {
        String id = UUID.randomUUID().toString();
        UsuarioLogado principal = new UsuarioLogado(usuario, List.of());
        registro.registerNewSession(id, principal);
        return id;
    }

    private static UsuarioForm form(String login, Perfil... perfis) {
        UsuarioForm form = new UsuarioForm();
        form.setLogin(login);
        form.setNome("Nome de teste");
        form.setSenha("Senha12345");
        form.setConfirmacao("Senha12345");
        form.setPerfis(Arrays.stream(perfis).map(Perfil::getId).toList());
        return form;
    }

    private static UsuarioForm comNome(UsuarioForm form, String nome) {
        form.setNome(nome);
        return form;
    }

    private static UsuarioForm comSenha(UsuarioForm form, String senha) {
        form.setSenha(senha);
        form.setConfirmacao(senha);
        return form;
    }

    private List<UsuarioListaDTO> listar(String texto, String situacao) {
        UsuarioFiltroDTO filtro = filtro(texto, situacao);
        filtro.prepararPaginacao(0, 1000);
        return servico.buscaPaginada(filtro).getContent();
    }

    private static UsuarioFiltroDTO filtro(String texto, String situacao) {
        UsuarioFiltroDTO filtro = new UsuarioFiltroDTO();
        filtro.setTexto(texto);
        filtro.setSituacao(situacao);
        return filtro;
    }
}
