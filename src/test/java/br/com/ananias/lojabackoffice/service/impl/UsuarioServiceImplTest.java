package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.support.EntidadesEmMemoria;
import br.com.ananias.lojabackoffice.util.TemaUtil;
import jakarta.validation.Validation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.naVersao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfilAdministrador;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PerfilRepository perfis;

    @Mock
    private PasswordEncoder codificador;

    @Mock
    private UsuarioLogadoService sessoes;

    private final List<Perfil> cadastrados = new ArrayList<>();
    private UsuarioServiceImpl servico;

    @BeforeEach
    void montar() {
        Acesso acesso = new Acesso();
        servico = new UsuarioServiceImpl(usuarios, perfis, codificador, acesso, new Concessao(acesso), sessoes,
                Validation.buildDefaultValidatorFactory().getValidator());
        when(codificador.encode(any())).thenAnswer(chamada -> "hash:" + chamada.getArgument(0));
        when(perfis.findAllComPermissoes()).thenReturn(cadastrados);
        when(usuarios.contarAdministradoresAtivos()).thenReturn(1L);
        when(usuarios.saveAndFlush(any())).thenAnswer(chamada -> EntidadesEmMemoria.comIdEVersao(chamada.getArgument(0)));
        when(usuarios.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
    }

    @AfterEach
    void sair() {
        EntidadesEmMemoria.sair();
    }

    @Test
    void incluiComValidacoesDeLoginNomeESenha() {
        comoUsuario(usuario(perfilAdministrador()));
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));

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
        assertThatThrownBy(() -> servico.incluir(form("semperfil")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("perfil");
        verify(usuarios, never()).saveAndFlush(any());

        servico.incluir(comNome(form("Maria.Souza", perfil), "  Maria  "));

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getLogin()).isEqualTo("maria.souza");
        assertThat(salvo.getValue().getNome()).isEqualTo("Maria");
        assertThat(salvo.getValue().getSenha()).isEqualTo("hash:Senha12345");
        assertThat(salvo.getValue().getPerfis()).containsExactly(perfil);

        when(usuarios.existsByLogin("maria.souza")).thenReturn(true);
        assertThatThrownBy(() -> servico.incluir(form("MARIA.SOUZA", perfil)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Já existe");
    }

    @Test
    void exigeAPermissaoNoServidor() {
        Usuario semPermissao = cadastrar(usuario(perfil(CodigoPermissao.USUARIO_VISUALIZAR)));
        comoUsuario(semPermissao);
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));

        assertThatThrownBy(() -> servico.incluir(form("novo", perfil))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(semPermissao.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(semPermissao.getId())).isInstanceOf(AccessDeniedException.class);
        verify(usuarios, never()).saveAndFlush(any());
        verify(usuarios, never()).delete(any(Usuario.class));
    }

    @Test
    void quemNaoEAdministradorNaoEscalaPermissoes() {
        Perfil gestor = cadastrar(perfil(CodigoPermissao.USUARIO_VISUALIZAR, CodigoPermissao.USUARIO_INCLUIR,
                CodigoPermissao.USUARIO_ALTERAR, CodigoPermissao.USUARIO_EXCLUIR, CodigoPermissao.INICIO_VISUALIZAR));
        Perfil administrador = cadastrar(perfilAdministrador());
        Perfil maior = cadastrar(perfil(CodigoPermissao.PERFIL_ALTERAR));
        Usuario outroAdministrador = cadastrar(usuario(administrador));
        comoUsuario(usuario(gestor));

        assertThatThrownBy(() -> servico.incluir(form("comadmin", administrador)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form("commaior", maior))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(outroAdministrador.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(outroAdministrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.opcoesDePerfil()).extracting(OpcaoPerfil::getId)
                .containsExactly(gestor.getId());
        verify(usuarios, never()).delete(any(Usuario.class));

        servico.incluir(form("permitido", gestor));
        verify(usuarios).saveAndFlush(any());
    }

    @Test
    void naoInativaNemExcluiASiMesmoNemTrocaAPropriaSenhaPorAqui() {
        Usuario admin = cadastrar(usuario(cadastrar(perfilAdministrador())));
        comoUsuario(admin);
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
        assertThat(admin.isAtivo()).isTrue();
        verify(usuarios, never()).delete(any(Usuario.class));
    }

    @Test
    void trocarSenhaInativarOuMudarPerfisEncerraAsSessoesDoUsuario() {
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Perfil outro = cadastrar(perfil(CodigoPermissao.PRODUTO_VISUALIZAR));
        Usuario alvo = cadastrar(usuario(perfil));
        comoUsuario(usuario(perfilAdministrador()));

        UsuarioForm nome = servico.paraAlterar(alvo.getId());
        nome.setNome("Outro nome");
        servico.alterar(nome);
        assertThat(alvo.getNome()).isEqualTo("Outro nome");
        verify(sessoes, never()).encerrarDoUsuarioAoConfirmar(anyLong());

        UsuarioForm senha = servico.paraAlterar(alvo.getId());
        senha.setSenha("NovaSenha123");
        senha.setConfirmacao("NovaSenha123");
        servico.alterar(senha);
        assertThat(alvo.getSenha()).isEqualTo("hash:NovaSenha123");

        UsuarioForm inativar = servico.paraAlterar(alvo.getId());
        inativar.setAtivo(false);
        servico.alterar(inativar);
        assertThat(alvo.isAtivo()).isFalse();

        UsuarioForm perfis = servico.paraAlterar(alvo.getId());
        perfis.setPerfis(List.of(outro.getId()));
        servico.alterar(perfis);
        assertThat(alvo.getPerfis()).containsExactly(outro);

        verify(sessoes, times(3)).encerrarDoUsuarioAoConfirmar(alvo.getId());
    }

    @Test
    void versaoAntigaNaoSobrescreve() {
        Usuario alvo = cadastrar(usuario(cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR))));
        comoUsuario(usuario(perfilAdministrador()));
        UsuarioForm aberto = servico.paraAlterar(alvo.getId());
        naVersao(alvo, 1);
        aberto.setNome("Segundo");

        assertThatThrownBy(() -> servico.alterar(aberto)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("outra pessoa");
        assertThat(alvo.getNome()).isNotEqualTo("Segundo");
    }

    @Test
    void naoDeixaOPainelSemAdministradorAtivo() {
        Usuario alvo = cadastrar(usuario(cadastrar(perfilAdministrador())));
        comoUsuario(usuario(perfilAdministrador()));
        when(usuarios.contarAdministradoresAtivos()).thenReturn(0L);
        UsuarioForm inativar = servico.paraAlterar(alvo.getId());
        inativar.setAtivo(false);

        assertThatThrownBy(() -> servico.alterar(inativar)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");
        assertThatThrownBy(() -> servico.excluir(alvo.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");
        verify(sessoes, never()).encerrarDoUsuarioAoConfirmar(anyLong());
    }

    @Test
    void excluiUsuarioSemVinculosEEncerraAsSessoes() {
        Usuario alvo = cadastrar(usuario(cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR))));
        Usuario comVinculo = cadastrar(usuario(cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR))));
        comoUsuario(usuario(perfilAdministrador()));
        doThrow(new DataIntegrityViolationException("fk")).when(usuarios).delete(comVinculo);

        servico.excluir(alvo.getId());

        verify(usuarios).delete(alvo);
        verify(sessoes).encerrarDoUsuarioAoConfirmar(alvo.getId());
        assertThatThrownBy(() -> servico.excluir(comVinculo.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Inative-o");
    }

    @Test
    void listaComPaginacaoOrdenacaoEFiltroValidado() {
        comoUsuario(usuario(perfilAdministrador()));
        UsuarioFiltroDTO decrescente = filtro("joao");
        decrescente.prepararPaginacao(10, 5);
        decrescente.prepararFiltros(Map.of("login",
                SortMeta.builder().field("login").order(SortOrder.DESCENDING).build()), null);

        servico.buscaPaginada(decrescente);

        ArgumentCaptor<Pageable> paginacao = ArgumentCaptor.forClass(Pageable.class);
        verify(usuarios).findAll(any(Specification.class), paginacao.capture());
        assertThat(paginacao.getValue().getPageNumber()).isEqualTo(2);
        assertThat(paginacao.getValue().getPageSize()).isEqualTo(5);
        assertThat(paginacao.getValue().getSort()).containsExactly(Sort.Order.desc("login"));
        verify(perfis, never()).findAllComPermissoes();

        assertThatThrownBy(() -> servico.buscaPaginada(filtro("a\u0000"))).isInstanceOf(NegocioException.class);
        UsuarioFiltroDTO padrao = filtro(null);
        servico.buscaPaginada(padrao);
        verify(usuarios, times(2)).findAll(any(Specification.class), paginacao.capture());
        assertThat(paginacao.getValue().getSort()).containsExactly(Sort.Order.asc("nome"), Sort.Order.asc("login"));
    }

    @Test
    void quemNaoEAdministradorNaoVeUsuarioAcimaDasSuasPermissoes() {
        Usuario administrador = cadastrar(usuario(cadastrar(perfilAdministrador())));
        Usuario acima = cadastrar(usuario(cadastrar(perfil(CodigoPermissao.PERFIL_EXCLUIR))));
        comoUsuario(usuario(perfil(CodigoPermissao.USUARIO_VISUALIZAR, CodigoPermissao.USUARIO_INCLUIR)));

        servico.buscaPaginada(filtro(null));

        verify(perfis).findAllComPermissoes();
        assertThatThrownBy(() -> servico.detalhar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.perfisFixos(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.paraIncluir().isInclusao()).isTrue();
    }

    @Test
    void temaETrocadoNaEntidadeDoUsuarioLogado() {
        Usuario logado = usuario(perfil(CodigoPermissao.APARENCIA_ALTERAR));
        Usuario outro = usuario(perfil(CodigoPermissao.APARENCIA_ALTERAR));
        Usuario carregado = usuario(perfil(CodigoPermissao.APARENCIA_ALTERAR));
        when(usuarios.findById(logado.getId())).thenReturn(Optional.of(carregado));
        comoUsuario(logado);

        servico.gravarTema("arya-blue");

        verify(usuarios).findById(logado.getId());
        verify(usuarios).flush();
        verify(usuarios, never()).save(any());
        assertThat(carregado.getTema()).isEqualTo("arya-blue");
        assertThat(outro.getTema()).isNull();
    }

    @Test
    void temaForaDaListaOuSemPermissaoERecusadoNoServidor() {
        comoUsuario(usuario(perfil(CodigoPermissao.APARENCIA_ALTERAR)));
        for (String invalido : Arrays.asList("tema-inventado", "", null, "../saga-blue")) {
            assertThatThrownBy(() -> servico.gravarTema(invalido)).isInstanceOf(NegocioException.class)
                    .hasMessage("Tema inválido.");
        }

        comoUsuario(usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR)));
        assertThatThrownBy(() -> servico.gravarTema("arya-blue")).isInstanceOf(AccessDeniedException.class);

        EntidadesEmMemoria.sair();
        assertThatThrownBy(() -> servico.gravarTema("arya-blue")).isInstanceOf(AccessDeniedException.class);
        verify(usuarios, never()).findById(anyLong());
        verify(usuarios, never()).flush();
    }

    @Test
    void temaGravadoQueSaiuDaListaCaiNoPadrao() {
        assertThat(TemaUtil.temaOuPadrao("luna-blue")).isEqualTo("luna-blue");
        assertThat(TemaUtil.temaOuPadrao(null)).isEqualTo("aura-light-emerald");
        assertThat(TemaUtil.temaOuPadrao("tema-removido")).isEqualTo("aura-light-emerald");
    }

    private Perfil cadastrar(Perfil perfil) {
        cadastrados.add(perfil);
        when(perfis.findById(perfil.getId())).thenReturn(Optional.of(perfil));
        return perfil;
    }

    private Usuario cadastrar(Usuario usuario) {
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        return usuario;
    }

    private static UsuarioForm form(String login, Perfil... perfis) {
        UsuarioForm form = new UsuarioForm();
        form.setLogin(login);
        form.setNome("Nome de teste");
        form.setSenha(EntidadesEmMemoria.SENHA);
        form.setConfirmacao(EntidadesEmMemoria.SENHA);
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

    @Test
    void primeiroAdministradorComBancoVazioECriadoComBcrypt12() {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(SegurancaConst.CUSTO_BCRYPT);
        Acesso acesso = new Acesso();
        UsuarioServiceImpl comBcrypt = new UsuarioServiceImpl(usuarios, perfis, bcrypt, acesso, new Concessao(acesso),
                sessoes, Validation.buildDefaultValidatorFactory().getValidator());
        Perfil administrador = perfilAdministrador();
        when(usuarios.count()).thenReturn(0L);
        when(perfis.findFirstByAdministradorTrueOrderById()).thenReturn(Optional.of(administrador));

        comBcrypt.criarPrimeiroAdministrador(" Admin ", "Admin12345");

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(salvo.capture());
        assertThat(salvo.getValue().getLogin()).isEqualTo("admin");
        assertThat(salvo.getValue().getSenha()).startsWith("$2a$12$");
        assertThat(bcrypt.matches("Admin12345", salvo.getValue().getSenha())).isTrue();
        assertThat(salvo.getValue().getPerfis()).containsExactly(administrador);
    }

    @Test
    void primeiroAdministradorNaoECriadoComUsuarioCadastradoOuSemVariaveis() {
        when(usuarios.count()).thenReturn(1L);
        servico.criarPrimeiroAdministrador("admin", "Admin12345");

        when(usuarios.count()).thenReturn(0L);
        servico.criarPrimeiroAdministrador("", "");
        servico.criarPrimeiroAdministrador(null, null);

        verify(usuarios, never()).save(any());
    }

    @Test
    void primeiroAdministradorComSenhaForaDaRegraImpedeASubida() {
        when(usuarios.count()).thenReturn(0L);

        assertThatThrownBy(() -> servico.criarPrimeiroAdministrador("admin", "fraca"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("LOJA_BO_ADMIN_SENHA");
        assertThatThrownBy(() -> servico.criarPrimeiroAdministrador("a", "Admin12345"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("LOJA_BO_ADMIN_LOGIN");
        verify(usuarios, never()).save(any());
    }

    private static UsuarioFiltroDTO filtro(String texto) {
        UsuarioFiltroDTO filtro = new UsuarioFiltroDTO();
        filtro.setTexto(texto);
        filtro.setSituacao("TODOS");
        return filtro;
    }
}
