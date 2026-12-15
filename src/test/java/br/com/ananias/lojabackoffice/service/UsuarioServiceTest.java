package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.support.Cenario;
import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.List;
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

        assertThatThrownBy(() -> servico.incluir(form("Joao.Silva", "João", "curta1", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("8 caracteres");
        assertThatThrownBy(() -> servico.incluir(form("joao", "João", "somenteletras", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("letra e número");
        assertThatThrownBy(() -> servico.incluir(form("jo\u0000ao", "João", "Senha12345", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("login");
        assertThatThrownBy(() -> servico.incluir(form("joao2", "Jo\u0007ão", "Senha12345", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("controle");
        assertThatThrownBy(() -> servico.incluir(form("joao3", "x".repeat(121), "Senha12345", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("120");
        UsuarioForm semPerfil = form(Cenario.unico("sem"), "Sem perfil", "Senha12345");
        assertThatThrownBy(() -> servico.incluir(semPerfil))
                .isInstanceOf(NegocioException.class).hasMessageContaining("perfil");

        String login = Cenario.unico("Maria.");
        Long id = servico.incluir(form(login, "  Maria  ", "Senha12345", perfil));

        Usuario salvo = usuarios.findById(id).orElseThrow();
        assertThat(salvo.getLogin()).isEqualTo(login.toLowerCase());
        assertThat(salvo.getNome()).isEqualTo("Maria");
        assertThat(salvo.getSenha()).startsWith("$2a$12$");
        assertThat(salvo.getUsuarioInclusao()).isEqualTo(usuarios.findByLogin(TesteDeIntegracao.ADMIN).orElseThrow().getId());
        assertThatThrownBy(() -> servico.incluir(form(login.toUpperCase(), "Outra", "Senha12345", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Já existe");
    }

    @Test
    void exigeAPermissaoNoServidor() {
        Usuario semPermissao = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR));
        cenario.comoUsuario(semPermissao);
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);

        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("x"), "X", "Senha12345", perfil)))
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

        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("y"), "Y", "Senha12345", cenario.perfilAdministrador())))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("y"), "Y", "Senha12345", maior)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.opcoesDePerfil()).extracting(OpcaoPerfil::getId)
                .contains(gestor.getId()).doesNotContain(maior.getId(), cenario.perfilAdministrador().getId());

        Long id = servico.incluir(form(Cenario.unico("z"), "Z", "Senha12345", gestor));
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
        cenario.usuario(marca + "a", true, cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.usuario(marca + "b", false, cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.comoAdministrador();

        assertThat(servico.listar(marca, null)).extracting(UsuarioResumo::getLogin).containsExactlyInAnyOrder(marca + "a", marca + "b");
        assertThat(servico.listar(marca, true)).extracting(UsuarioResumo::getLogin).containsExactly(marca + "a");
        assertThat(servico.listar(marca, false)).extracting(UsuarioResumo::getLogin).containsExactly(marca + "b");
        assertThat(servico.listar("%", null)).isEmpty();
        assertThatThrownBy(() -> servico.listar("a\u0000", null)).isInstanceOf(NegocioException.class);
    }

    @Test
    void quemNaoEAdministradorNaoVeUsuarioAcimaDasSuasPermissoes() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.USUARIO_VISUALIZAR,
                CodigoPermissao.USUARIO_INCLUIR));
        Usuario administrador = cenario.usuario(cenario.perfilAdministrador());
        Usuario acima = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_EXCLUIR));
        cenario.comoUsuario(operador);

        assertThat(servico.listar(null, null)).extracting(UsuarioResumo::getId)
                .contains(operador.getId()).doesNotContain(administrador.getId(), acima.getId());
        assertThatThrownBy(() -> servico.detalhar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.perfisFixos(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.paraIncluir().isInclusao()).isTrue();
    }

    private String abrirSessao(Usuario usuario) {
        String id = UUID.randomUUID().toString();
        UsuarioLogado principal = new UsuarioLogado(usuario.getId(), usuario.getLogin(), usuario.getNome(), List.of());
        registro.registerNewSession(id, principal);
        return id;
    }

    private static UsuarioForm form(String login, String nome, String senha, Perfil... perfis) {
        UsuarioForm form = new UsuarioForm();
        form.setLogin(login);
        form.setNome(nome);
        form.setSenha(senha);
        form.setConfirmacao(senha);
        form.setPerfis(Arrays.stream(perfis).map(Perfil::getId).toList());
        return form;
    }
}
