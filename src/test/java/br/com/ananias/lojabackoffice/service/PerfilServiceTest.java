package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.ItemDePermissao;
import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.PermissaoRepository;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class PerfilServiceTest {

    @Autowired
    private PerfilService servico;

    @Autowired
    private PerfilRepository perfis;

    @Autowired
    private PermissaoRepository permissoes;

    @Autowired
    private Cenario cenario;

    @Autowired
    private SessionRegistry registro;

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void permissoesDoBancoSaoAsDoCodigo() {
        List<String> folhas = permissoes.findAllComPai().stream()
                .filter(permissao -> permissao.getPai() != null)
                .map(permissao -> permissao.getCodigo())
                .toList();

        assertThat(folhas).containsExactlyInAnyOrderElementsOf(
                Arrays.stream(CodigoPermissao.values()).map(Enum::name).toList());
    }

    @Test
    void incluiAlteraEExcluiPerfil() {
        cenario.comoAdministrador();
        String nome = Cenario.unico("Vendas ");

        Long id = servico.incluir(form(nome, false), List.of("PRODUTO_VISUALIZAR", "PRODUTO_INCLUIR"));
        assertThat(servico.detalhar(id).getQuantidadeDePermissoes()).isEqualTo(2);
        assertThatThrownBy(() -> servico.incluir(form(nome.toUpperCase(), false), List.of()))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Já existe");
        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("x"), false), List.of("PRODUTOS")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("desconhecida");
        assertThatThrownBy(() -> servico.incluir(form("Ruim\u0001", false), List.of()))
                .isInstanceOf(NegocioException.class).hasMessageContaining("controle");

        PerfilForm alteracao = servico.paraAlterar(id);
        alteracao.setAtivo(false);
        servico.alterar(alteracao, List.of("PRODUTO_VISUALIZAR"));
        assertThat(servico.detalhar(id).isAtivo()).isFalse();
        assertThat(servico.permissoesDe(id)).flatExtracting(GrupoDePermissoes::getItens)
                .extracting(ItemDePermissao::getCodigo).containsExactly("PRODUTO_VISUALIZAR");

        servico.excluir(id);
        assertThat(perfis.findById(id)).isEmpty();
    }

    @Test
    void naoExcluiPerfilEmUso() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        cenario.usuario(perfil);
        cenario.comoAdministrador();

        assertThatThrownBy(() -> servico.excluir(perfil.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("usuários");
    }

    @Test
    void quemNaoEAdministradorNaoConcedeOQueNaoTem() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_VISUALIZAR,
                CodigoPermissao.PERFIL_INCLUIR, CodigoPermissao.PERFIL_ALTERAR, CodigoPermissao.PRODUTO_VISUALIZAR));
        Perfil maior = cenario.perfil(CodigoPermissao.USUARIO_EXCLUIR);
        cenario.comoUsuario(operador);

        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("a"), false), List.of("USUARIO_EXCLUIR")))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form(Cenario.unico("a"), true), List.of()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(maior.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(cenario.perfilAdministrador().getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(servico.gruposParaEdicao(null)).flatExtracting(GrupoDePermissoes::getItens)
                .extracting(ItemDePermissao::getCodigo)
                .containsExactlyInAnyOrder("PERFIL_VISUALIZAR", "PERFIL_INCLUIR", "PERFIL_ALTERAR", "PRODUTO_VISUALIZAR");

        Long id = servico.incluir(form(Cenario.unico("b"), false), List.of("PRODUTO_VISUALIZAR"));
        assertThat(perfis.findById(id)).isPresent();
    }

    @Test
    void naoDeixaOPainelSemAdministradorAtivo() {
        cenario.comoAdministrador();
        Long administrador = cenario.perfilAdministrador().getId();

        PerfilForm inativar = servico.paraAlterar(administrador);
        inativar.setAtivo(false);
        assertThatThrownBy(() -> servico.alterar(inativar, List.of())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");

        PerfilForm desmarcar = servico.paraAlterar(administrador);
        desmarcar.setAdministrador(false);
        assertThatThrownBy(() -> servico.alterar(desmarcar, List.of())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("administrador ativo");

        assertThat(perfis.findById(administrador).orElseThrow().isAtivo()).isTrue();
    }

    @Test
    void mudarPermissoesEncerraAsSessoesDeQuemTemOPerfil() {
        Perfil perfil = cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR);
        Usuario usuario = cenario.usuario(perfil);
        String sessao = UUID.randomUUID().toString();
        registro.registerNewSession(sessao, new UsuarioLogado(usuario, List.of()));
        cenario.comoAdministrador();

        PerfilForm form = servico.paraAlterar(perfil.getId());
        servico.alterar(form, List.of("INICIO_VISUALIZAR", "PRODUTO_VISUALIZAR"));

        assertThat(registro.getSessionInformation(sessao).isExpired()).isTrue();
    }

    @Test
    void quemNaoEAdministradorNaoVePerfilAcimaDasSuasPermissoes() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_VISUALIZAR,
                CodigoPermissao.PERFIL_ALTERAR, CodigoPermissao.PRODUTO_VISUALIZAR));
        Perfil dentro = cenario.perfil(CodigoPermissao.PRODUTO_VISUALIZAR);
        Perfil acima = cenario.perfil(CodigoPermissao.USUARIO_EXCLUIR);
        Long administrador = cenario.perfilAdministrador().getId();
        cenario.comoUsuario(operador);

        PerfilFiltroDTO filtro = new PerfilFiltroDTO();
        filtro.prepararPaginacao(0, 1000);
        assertThat(servico.buscaPaginada(filtro)).extracting(PerfilListaDTO::getId)
                .contains(dentro.getId()).doesNotContain(acima.getId(), administrador);
        assertThatThrownBy(() -> servico.detalhar(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.permissoesDe(administrador)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.gruposParaEdicao(acima.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
    }

    private static PerfilForm form(String nome, boolean administrador) {
        PerfilForm form = new PerfilForm();
        form.setNome(nome);
        form.setAdministrador(administrador);
        return form;
    }
}
