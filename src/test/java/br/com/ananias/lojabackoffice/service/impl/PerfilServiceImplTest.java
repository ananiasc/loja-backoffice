package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.ItemDePermissao;
import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.PermissaoRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.support.EntidadesEmMemoria;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.naVersao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfilAdministrador;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PerfilServiceImplTest {

    @Mock
    private PerfilRepository perfis;

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PermissaoRepository permissoes;

    @Mock
    private UsuarioLogadoService sessoes;

    private final List<Perfil> cadastrados = new ArrayList<>();
    private PerfilServiceImpl servico;

    @BeforeEach
    void montar() {
        Acesso acesso = new Acesso();
        servico = new PerfilServiceImpl(perfis, usuarios, new PermissaoServiceImpl(permissoes), acesso,
                new Concessao(acesso), sessoes, Validation.buildDefaultValidatorFactory().getValidator());
        when(permissoes.findAllComPai()).thenReturn(EntidadesEmMemoria.todasAsPermissoes());
        when(permissoes.findByCodigoIn(anyCollection())).thenAnswer(chamada ->
                EntidadesEmMemoria.permissoesDe(chamada.<Collection<String>>getArgument(0)));
        when(perfis.findAllComPermissoes()).thenReturn(cadastrados);
        when(perfis.saveAndFlush(any())).thenAnswer(chamada -> EntidadesEmMemoria.comIdEVersao(chamada.getArgument(0)));
        when(perfis.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        when(usuarios.contarAdministradoresAtivos()).thenReturn(1L);
    }

    @AfterEach
    void sair() {
        EntidadesEmMemoria.sair();
    }

    @Test
    void incluiAlteraEExcluiPerfil() {
        comoUsuario(usuario(perfilAdministrador()));

        servico.incluir(form("  Vendas  ", false), List.of("PRODUTO_VISUALIZAR", "PRODUTO_INCLUIR"));

        ArgumentCaptor<Perfil> salvo = ArgumentCaptor.forClass(Perfil.class);
        verify(perfis).saveAndFlush(salvo.capture());
        assertThat(salvo.getValue().getNome()).isEqualTo("Vendas");
        assertThat(salvo.getValue().codigos()).containsExactlyInAnyOrder("PRODUTO_VISUALIZAR", "PRODUTO_INCLUIR");

        when(perfis.existeNome(eq("VENDAS"), isNull())).thenReturn(true);
        assertThatThrownBy(() -> servico.incluir(form("VENDAS", false), List.of()))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Já existe");
        assertThatThrownBy(() -> servico.incluir(form("Outro", false), List.of("PRODUTOS")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("desconhecida");
        assertThatThrownBy(() -> servico.incluir(form("Ruim\u0001", false), List.of()))
                .isInstanceOf(NegocioException.class).hasMessageContaining("controle");

        Perfil perfil = cadastrar(perfil(CodigoPermissao.PRODUTO_VISUALIZAR, CodigoPermissao.PRODUTO_INCLUIR));
        PerfilForm alteracao = servico.paraAlterar(perfil.getId());
        alteracao.setAtivo(false);
        servico.alterar(alteracao, List.of("PRODUTO_VISUALIZAR"));
        assertThat(perfil.isAtivo()).isFalse();
        assertThat(servico.permissoesDe(perfil.getId())).flatExtracting(GrupoDePermissoes::getItens)
                .extracting(ItemDePermissao::getCodigo).containsExactly("PRODUTO_VISUALIZAR");

        servico.excluir(perfil.getId());
        verify(perfis).delete(perfil);
    }

    @Test
    void naoExcluiPerfilEmUso() {
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        when(usuarios.existeComPerfil(perfil.getId())).thenReturn(true);
        comoUsuario(usuario(perfilAdministrador()));

        assertThatThrownBy(() -> servico.excluir(perfil.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("usuários");
        verify(perfis, never()).delete(any(Perfil.class));
    }

    @Test
    void quemNaoEAdministradorNaoConcedeOQueNaoTem() {
        Perfil maior = cadastrar(perfil(CodigoPermissao.USUARIO_EXCLUIR));
        Perfil administrador = cadastrar(perfilAdministrador());
        comoUsuario(usuario(perfil(CodigoPermissao.PERFIL_VISUALIZAR, CodigoPermissao.PERFIL_INCLUIR,
                CodigoPermissao.PERFIL_ALTERAR, CodigoPermissao.PRODUTO_VISUALIZAR)));

        assertThatThrownBy(() -> servico.incluir(form("a", false), List.of("USUARIO_EXCLUIR")))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form("b", true), List.of()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(maior.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(servico.gruposParaEdicao(null)).flatExtracting(GrupoDePermissoes::getItens)
                .extracting(ItemDePermissao::getCodigo)
                .containsExactlyInAnyOrder("PERFIL_VISUALIZAR", "PERFIL_INCLUIR", "PERFIL_ALTERAR", "PRODUTO_VISUALIZAR");
        verify(perfis, never()).saveAndFlush(any());

        servico.incluir(form("c", false), List.of("PRODUTO_VISUALIZAR"));
        verify(perfis).saveAndFlush(any());
    }

    @Test
    void naoDeixaOPainelSemAdministradorAtivo() {
        Perfil administrador = cadastrar(perfilAdministrador());
        comoUsuario(usuario(perfilAdministrador()));
        when(usuarios.contarAdministradoresAtivos()).thenReturn(0L);

        PerfilForm inativar = servico.paraAlterar(administrador.getId());
        inativar.setAtivo(false);
        assertThatThrownBy(() -> servico.alterar(inativar, List.of())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");

        PerfilForm desmarcar = servico.paraAlterar(administrador.getId());
        desmarcar.setAdministrador(false);
        assertThatThrownBy(() -> servico.alterar(desmarcar, List.of())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");
        verify(sessoes, never()).encerrarDoUsuarioAoConfirmar(anyLong());
    }

    @Test
    void mudarPermissoesEncerraAsSessoesDeQuemTemOPerfil() {
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        when(usuarios.idsComPerfil(perfil.getId())).thenReturn(List.of(7L, 8L));
        comoUsuario(usuario(perfilAdministrador()));

        PerfilForm soNome = servico.paraAlterar(perfil.getId());
        soNome.setNome("Outro nome");
        servico.alterar(soNome, List.of("INICIO_VISUALIZAR"));
        verify(sessoes, never()).encerrarDoUsuarioAoConfirmar(anyLong());

        PerfilForm form = servico.paraAlterar(perfil.getId());
        servico.alterar(form, List.of("INICIO_VISUALIZAR", "PRODUTO_VISUALIZAR"));

        verify(sessoes).encerrarDoUsuarioAoConfirmar(7L);
        verify(sessoes).encerrarDoUsuarioAoConfirmar(8L);
    }

    @Test
    void versaoAntigaNaoSobrescreve() {
        Perfil perfil = cadastrar(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        comoUsuario(usuario(perfilAdministrador()));
        PerfilForm aberto = servico.paraAlterar(perfil.getId());
        naVersao(perfil, 1);
        aberto.setNome("Segundo");

        assertThatThrownBy(() -> servico.alterar(aberto, List.of("INICIO_VISUALIZAR")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("outra pessoa");
        assertThat(perfil.getNome()).isNotEqualTo("Segundo");
    }

    @Test
    void quemNaoEAdministradorNaoVePerfilAcimaDasSuasPermissoes() {
        Perfil acima = cadastrar(perfil(CodigoPermissao.USUARIO_EXCLUIR));
        Perfil administrador = cadastrar(perfilAdministrador());
        comoUsuario(usuario(perfil(CodigoPermissao.PERFIL_VISUALIZAR, CodigoPermissao.PERFIL_ALTERAR,
                CodigoPermissao.PRODUTO_VISUALIZAR)));

        servico.buscaPaginada(new PerfilFiltroDTO());

        verify(perfis).findAllComPermissoes();
        assertThatThrownBy(() -> servico.detalhar(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.permissoesDe(administrador.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.gruposParaEdicao(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
    }

    private Perfil cadastrar(Perfil perfil) {
        cadastrados.add(perfil);
        when(perfis.buscarComPermissoes(perfil.getId())).thenReturn(Optional.of(perfil));
        return perfil;
    }

    private static PerfilForm form(String nome, boolean administrador) {
        PerfilForm form = new PerfilForm();
        form.setNome(nome);
        form.setAdministrador(administrador);
        return form;
    }
}
