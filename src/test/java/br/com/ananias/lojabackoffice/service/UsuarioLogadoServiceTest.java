package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class UsuarioLogadoServiceTest {

    @Autowired
    private UsuarioLogadoService servico;

    @Autowired
    private SessionRegistry registro;

    @Autowired
    private Cenario cenario;

    private final List<String> sessoesCriadas = new ArrayList<>();

    @AfterEach
    void limpar() {
        sessoesCriadas.forEach(registro::removeSessionInformation);
        SecurityContextHolder.clearContext();
    }

    @Test
    void listaSoQuemTemSessaoComAQuantidadeEAConcessao() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.SESSAO_VISUALIZAR,
                CodigoPermissao.SESSAO_ENCERRAR, CodigoPermissao.INICIO_VISUALIZAR));
        Usuario comum = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Usuario acima = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_EXCLUIR));
        Usuario semSessao = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        abrirSessao(comum);
        abrirSessao(comum);
        abrirSessao(acima);
        cenario.comoUsuario(operador);

        Map<String, UsuarioLogadoListaDTO> linhas = listar();

        assertThat(linhas).containsKeys(comum.getLogin(), acima.getLogin()).doesNotContainKey(semSessao.getLogin());
        assertThat(linhas.get(comum.getLogin()).getQuantidadeDeSessoes()).isEqualTo(2);
        assertThat(linhas.get(comum.getLogin()).getUltimaRequisicao()).isNotNull();
        assertThat(linhas.get(comum.getLogin()).isGerivel()).isTrue();
        assertThat(linhas.get(acima.getLogin()).isGerivel()).isFalse();

        UsuarioLogadoFiltroDTO porLogin = new UsuarioLogadoFiltroDTO();
        porLogin.setLogin(comum.getLogin().toUpperCase());
        assertThat(servico.buscaPaginada(porLogin).getContent()).extracting(UsuarioLogadoListaDTO::getLogin)
                .containsExactly(comum.getLogin());
        UsuarioLogadoFiltroDTO porNome = new UsuarioLogadoFiltroDTO();
        porNome.setNome(acima.getNome());
        assertThat(servico.buscaPaginada(porNome).getContent()).extracting(UsuarioLogadoListaDTO::getLogin)
                .containsExactly(acima.getLogin());
        UsuarioLogadoFiltroDTO invalido = new UsuarioLogadoFiltroDTO();
        invalido.setNome("a\u0000");
        assertThatThrownBy(() -> servico.buscaPaginada(invalido)).isInstanceOf(NegocioException.class);
    }

    @Test
    void encerraTodasAsSessoesDoLoginSoDentroDaConcessao() {
        Usuario operador = cenario.usuario(cenario.perfil(CodigoPermissao.SESSAO_VISUALIZAR,
                CodigoPermissao.SESSAO_ENCERRAR, CodigoPermissao.INICIO_VISUALIZAR));
        Usuario comum = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        Usuario acima = cenario.usuario(cenario.perfil(CodigoPermissao.PERFIL_EXCLUIR));
        String primeira = abrirSessao(comum);
        String segunda = abrirSessao(comum);
        String deAcima = abrirSessao(acima);
        cenario.comoUsuario(operador);

        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(acima.getLogin()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(registro.getSessionInformation(deAcima).isExpired()).isFalse();
        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(operador.getLogin()))
                .isInstanceOf(NegocioException.class);

        servico.invalidarSessaoPorLogin(comum.getLogin());

        assertThat(registro.getSessionInformation(primeira).isExpired()).isTrue();
        assertThat(registro.getSessionInformation(segunda).isExpired()).isTrue();
    }

    @Test
    void semAPermissaoNaoListaNemEncerra() {
        Usuario comum = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        String sessao = abrirSessao(comum);
        cenario.comoUsuario(comum);

        assertThatThrownBy(() -> servico.buscaPaginada(new UsuarioLogadoFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.invalidarSessaoPorLogin(comum.getLogin()))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(registro.getSessionInformation(sessao).isExpired()).isFalse();
    }

    private String abrirSessao(Usuario usuario) {
        UsuarioLogado principal = cenario.comoUsuario(usuario);
        String id = UUID.randomUUID().toString();
        registro.registerNewSession(id, principal);
        sessoesCriadas.add(id);
        SessionInformation sessao = registro.getSessionInformation(id);
        sessao.refreshLastRequest();
        return id;
    }

    private Map<String, UsuarioLogadoListaDTO> listar() {
        UsuarioLogadoFiltroDTO filtro = new UsuarioLogadoFiltroDTO();
        filtro.prepararPaginacao(0, 1000);
        return servico.buscaPaginada(filtro).getContent().stream()
                .collect(Collectors.toMap(UsuarioLogadoListaDTO::getLogin, Function.identity()));
    }
}
