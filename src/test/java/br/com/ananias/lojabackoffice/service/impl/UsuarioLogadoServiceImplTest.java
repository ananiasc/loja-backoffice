package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.support.EntidadesEmMemoria;
import jakarta.validation.Validation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioLogadoServiceImplTest {

    @Mock
    private SessionRegistry registro;

    @Mock
    private UsuarioRepository usuarios;

    private final List<Object> principais = new ArrayList<>();
    private UsuarioLogadoServiceImpl servico;

    @BeforeEach
    void montar() {
        Acesso acesso = new Acesso();
        servico = new UsuarioLogadoServiceImpl(registro, usuarios, acesso, new Concessao(acesso),
                Validation.buildDefaultValidatorFactory().getValidator());
        when(registro.getAllPrincipals()).thenReturn(principais);
        when(registro.getAllSessions(any(), eq(false))).thenReturn(List.of());
    }

    @AfterEach
    void sair() {
        EntidadesEmMemoria.sair();
    }

    @Test
    void listaSoQuemTemSessaoComAQuantidadeEAConcessao() {
        Usuario operador = usuario(perfil(CodigoPermissao.SESSAO_VISUALIZAR, CodigoPermissao.SESSAO_ENCERRAR,
                CodigoPermissao.INICIO_VISUALIZAR));
        Usuario comum = usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Usuario acima = usuario(perfil(CodigoPermissao.PERFIL_EXCLUIR));
        abrirSessoes(comum, 2);
        abrirSessoes(acima, 1);
        when(usuarios.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(comum, acima)));
        comoUsuario(operador);

        Map<String, UsuarioLogadoListaDTO> linhas = servico.buscaPaginada(new UsuarioLogadoFiltroDTO()).getContent()
                .stream().collect(Collectors.toMap(UsuarioLogadoListaDTO::getLogin, Function.identity()));

        assertThat(linhas).containsOnlyKeys(comum.getLogin(), acima.getLogin());
        assertThat(linhas.get(comum.getLogin()).getQuantidadeDeSessoes()).isEqualTo(2);
        assertThat(linhas.get(comum.getLogin()).getUltimaRequisicao()).isNotNull();
        assertThat(linhas.get(comum.getLogin()).isGerivel()).isTrue();
        assertThat(linhas.get(acima.getLogin()).isGerivel()).isFalse();
    }

    @Test
    void semSessaoAbertaNaoConsultaOBancoEFiltroInvalidoERecusado() {
        comoUsuario(usuario(perfil(CodigoPermissao.SESSAO_VISUALIZAR)));

        assertThat(servico.buscaPaginada(new UsuarioLogadoFiltroDTO())).isEmpty();
        verify(usuarios, never()).findAll(any(Specification.class), any(Pageable.class));

        UsuarioLogadoFiltroDTO invalido = new UsuarioLogadoFiltroDTO();
        invalido.setNome("a\u0000");
        assertThatThrownBy(() -> servico.buscaPaginada(invalido)).isInstanceOf(NegocioException.class);
    }

    @Test
    void encerraTodasAsSessoesDoLoginSoDentroDaConcessao() {
        Usuario operador = usuario(perfil(CodigoPermissao.SESSAO_VISUALIZAR, CodigoPermissao.SESSAO_ENCERRAR,
                CodigoPermissao.INICIO_VISUALIZAR));
        Usuario comum = usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Usuario acima = usuario(perfil(CodigoPermissao.PERFIL_EXCLUIR));
        List<SessionInformation> doComum = abrirSessoes(comum, 2);
        List<SessionInformation> deAcima = abrirSessoes(acima, 1);
        cadastrar(operador, comum, acima);
        comoUsuario(operador);

        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(acima.getLogin()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(deAcima).noneMatch(SessionInformation::isExpired);
        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(operador.getLogin()))
                .isInstanceOf(NegocioException.class);

        servico.invalidarSessaoPorLogin(comum.getLogin());

        assertThat(doComum).allMatch(SessionInformation::isExpired);
        assertThat(deAcima).noneMatch(SessionInformation::isExpired);
    }

    @Test
    void semAPermissaoNaoListaNemEncerra() {
        Usuario comum = usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        List<SessionInformation> sessoes = abrirSessoes(comum, 1);
        cadastrar(comum);
        comoUsuario(comum);

        assertThatThrownBy(() -> servico.buscaPaginada(new UsuarioLogadoFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(comum.getLogin()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(sessoes).noneMatch(SessionInformation::isExpired);
    }

    @Test
    void encerrarDoUsuarioMantemASessaoAtual() {
        Usuario usuario = usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        List<SessionInformation> sessoes = abrirSessoes(usuario, 2);

        servico.encerrarDoUsuario(usuario.getId(), sessoes.get(0).getSessionId());

        assertThat(sessoes.get(0).isExpired()).isFalse();
        assertThat(sessoes.get(1).isExpired()).isTrue();
    }

    private List<SessionInformation> abrirSessoes(Usuario usuario, int quantidade) {
        UsuarioLogado principal = new UsuarioLogado(usuario, List.of());
        List<SessionInformation> sessoes = new ArrayList<>();
        for (int vez = 0; vez < quantidade; vez++) {
            sessoes.add(new SessionInformation(principal, UUID.randomUUID().toString(), new Date()));
        }
        principais.add(principal);
        when(registro.getAllSessions(principal, false)).thenReturn(sessoes);
        return sessoes;
    }

    private void cadastrar(Usuario... cadastrados) {
        for (Usuario usuario : cadastrados) {
            when(usuarios.findByLogin(usuario.getLogin())).thenReturn(Optional.of(usuario));
        }
    }
}
