package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ClienteListaDTO;
import br.com.ananias.lojabackoffice.dto.ClienteResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Cliente;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.ClienteRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import jakarta.persistence.Column;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.Repository;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.cliente;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.sair;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClienteServiceImplTest {

    @Mock
    private ClienteRepository clientes;

    @Mock
    private Root<Cliente> root;

    @Mock
    private CriteriaQuery<?> consulta;

    @Mock
    private CriteriaBuilder cb;

    @Mock
    private Path<Object> caminho;

    @Mock
    private Expression<String> minusculo;

    private ClienteServiceImpl servico;

    @BeforeEach
    void montar() {
        servico = new ClienteServiceImpl(clientes, new Acesso(), Validation.buildDefaultValidatorFactory().getValidator());
        when(clientes.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        when(root.get(anyString())).thenReturn(caminho);
        when(cb.lower(any())).thenReturn(minusculo);
    }

    @AfterEach
    void limpar() {
        sair();
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtroPorNomeEEmailSemDiferenciarMaiusculasEOrdemPorNome() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        when(clientes.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(ana)));
        ClienteFiltroDTO filtro = new ClienteFiltroDTO();
        filtro.setNome("  ANA ");
        filtro.setEmail("Exemplo.COM");

        List<ClienteListaDTO> lista = servico.buscaPaginada(filtro).getContent();

        assertThat(lista).extracting(ClienteListaDTO::getNome, ClienteListaDTO::getEmail)
                .containsExactly(tuple("Ana Souza", "ana@exemplo.com"));
        ArgumentCaptor<Specification<Cliente>> especificacao = ArgumentCaptor.forClass(Specification.class);
        ArgumentCaptor<Pageable> paginacao = ArgumentCaptor.forClass(Pageable.class);
        verify(clientes).findAll(especificacao.capture(), paginacao.capture());
        assertThat(paginacao.getValue().getSort()).isEqualTo(Sort.by("nome", "id"));

        especificacao.getValue().toPredicate(root, consulta, cb);
        verify(root).get("nome");
        verify(root).get("email");
        verify(cb).like(eq(minusculo), eq("%ana%"), eq('\\'));
        verify(cb).like(eq(minusculo), eq("%exemplo.com%"), eq('\\'));
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtroVazioNaoRestringeNada() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);

        servico.buscaPaginada(new ClienteFiltroDTO());

        ArgumentCaptor<Specification<Cliente>> especificacao = ArgumentCaptor.forClass(Specification.class);
        verify(clientes).findAll(especificacao.capture(), any(Pageable.class));
        especificacao.getValue().toPredicate(root, consulta, cb);
        verify(root, never()).get(anyString());
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtroInvalidoERecusadoSemConsultar() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);
        ClienteFiltroDTO comControle = new ClienteFiltroDTO();
        comControle.setNome("a\u0000b");
        ClienteFiltroDTO emailLongo = new ClienteFiltroDTO();
        emailLongo.setEmail("x".repeat(255));

        assertThatThrownBy(() -> servico.buscaPaginada(comControle)).isInstanceOf(NegocioException.class)
                .hasMessage("Filtro inválido.");
        assertThatThrownBy(() -> servico.buscaPaginada(emailLongo)).isInstanceOf(NegocioException.class);
        verify(clientes, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void detalharTrazOsDadosEQuemBloqueou() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        Usuario operador = usuario(perfil(CodigoPermissao.CLIENTE_BLOQUEAR));
        ana.bloquear("Chargeback", operador.getId());
        when(clientes.detalhar(ana.getId())).thenReturn(Optional.of(new ClienteResumo(ana, operador)));

        ClienteResumo detalhe = servico.detalhar(ana.getId());

        assertThat(detalhe.getNome()).isEqualTo("Ana Souza");
        assertThat(detalhe.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(detalhe.getCriadoEm()).isEqualTo(Instant.parse("2026-12-15T13:30:00Z"));
        assertThat(detalhe.isAtivo()).isFalse();
        assertThat(detalhe.getMotivoBloqueio()).isEqualTo("Chargeback");
        assertThat(detalhe.getBloqueadoPor()).isEqualTo(operador.getNome());
        assertThat(detalhe.getDataDoBloqueio()).isNotNull();
        assertThatThrownBy(() -> servico.detalhar(null)).isInstanceOf(NegocioException.class)
                .hasMessage("Cliente não encontrado.");
        assertThatThrownBy(() -> servico.detalhar(999_999L)).isInstanceOf(NegocioException.class)
                .hasMessage("Cliente não encontrado.");
    }

    @Test
    @SuppressWarnings("unchecked")
    void consultarExigeAPermissaoDeVisualizarClientes() {
        entrarCom(CodigoPermissao.USUARIO_VISUALIZAR, CodigoPermissao.PRODUTO_VISUALIZAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");

        assertThatThrownBy(() -> servico.buscaPaginada(new ClienteFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(ana.getId())).isInstanceOf(AccessDeniedException.class);
        verify(clientes, never()).findAll(any(Specification.class), any(Pageable.class));
        verify(clientes, never()).detalhar(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtroPorSituacao() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);
        ClienteFiltroDTO filtro = new ClienteFiltroDTO();
        filtro.setSituacao("BLOQUEADOS");

        servico.buscaPaginada(filtro);

        ArgumentCaptor<Specification<Cliente>> especificacao = ArgumentCaptor.forClass(Specification.class);
        verify(clientes).findAll(especificacao.capture(), any(Pageable.class));
        especificacao.getValue().toPredicate(root, consulta, cb);
        verify(root).get("ativo");
        verify(cb).equal(caminho, false);
        assertThat(new ClienteFiltroDTO().getAtivo()).isNull();
        filtro.setSituacao("ATIVOS");
        assertThat(filtro.getAtivo()).isTrue();
    }

    @Test
    void bloquearGravaMotivoDataEOperador() {
        Usuario operador = entrarCom(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        when(clientes.buscarParaBloqueio(ana.getId())).thenReturn(Optional.of(ana));
        Instant antes = Instant.now();

        servico.bloquear(ana.getId(), "  Fraude no cartão \n confirmada  ");

        assertThat(ana.isAtivo()).isFalse();
        assertThat(ana.getMotivoBloqueio()).isEqualTo("Fraude no cartão \n confirmada");
        assertThat(ana.getDataBloqueio()).isBetween(antes, Instant.now());
        assertThat(ana.getUsuarioBloqueio()).isEqualTo(operador.getId());
        assertThat(ana.getNome()).isEqualTo("Ana Souza");
        assertThat(ana.getEmail()).isEqualTo("ana@exemplo.com");
        assertThat(ana.getCriadoEm()).isEqualTo(Instant.parse("2026-12-15T13:30:00Z"));
    }

    @Test
    void bloquearSemMotivoGravaMotivoNulo() {
        entrarCom(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        when(clientes.buscarParaBloqueio(ana.getId())).thenReturn(Optional.of(ana));

        servico.bloquear(ana.getId(), "   ");

        assertThat(ana.isAtivo()).isFalse();
        assertThat(ana.getMotivoBloqueio()).isNull();
    }

    @Test
    void desbloquearVoltaAtivoELimpaOsDadosDoBloqueio() {
        entrarCom(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        ana.bloquear("Chargeback", 7L);
        when(clientes.buscarParaBloqueio(ana.getId())).thenReturn(Optional.of(ana));

        servico.desbloquear(ana.getId());

        assertThat(ana.isAtivo()).isTrue();
        assertThat(ana.getMotivoBloqueio()).isNull();
        assertThat(ana.getDataBloqueio()).isNull();
        assertThat(ana.getUsuarioBloqueio()).isNull();
        assertThat(ana.getNome()).isEqualTo("Ana Souza");
        assertThat(ana.getEmail()).isEqualTo("ana@exemplo.com");
    }

    @Test
    void recusaBloquearOBloqueadoEDesbloquearOAtivo() {
        entrarCom(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente ativo = cliente("Ana Souza", "ana@exemplo.com");
        Cliente bloqueado = cliente("Bruno Lima", "bruno@exemplo.com");
        bloqueado.bloquear("Primeiro motivo", 7L);
        when(clientes.buscarParaBloqueio(ativo.getId())).thenReturn(Optional.of(ativo));
        when(clientes.buscarParaBloqueio(bloqueado.getId())).thenReturn(Optional.of(bloqueado));

        assertThatThrownBy(() -> servico.bloquear(bloqueado.getId(), "Outro motivo"))
                .isInstanceOf(NegocioException.class).hasMessage("Este cliente já está bloqueado.");
        assertThatThrownBy(() -> servico.desbloquear(ativo.getId()))
                .isInstanceOf(NegocioException.class).hasMessage("Este cliente não está bloqueado.");
        assertThat(bloqueado.getMotivoBloqueio()).isEqualTo("Primeiro motivo");
        assertThat(ativo.isAtivo()).isTrue();
    }

    @Test
    void recusaMotivoInvalidoEClienteInexistente() {
        entrarCom(CodigoPermissao.CLIENTE_BLOQUEAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        when(clientes.buscarParaBloqueio(ana.getId())).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servico.bloquear(ana.getId(), "x".repeat(501)))
                .isInstanceOf(NegocioException.class).hasMessage("O motivo deve ter até 500 caracteres.");
        assertThatThrownBy(() -> servico.bloquear(ana.getId(), "a\u0000b"))
                .isInstanceOf(NegocioException.class);
        assertThatThrownBy(() -> servico.bloquear(999_999L, null))
                .isInstanceOf(NegocioException.class).hasMessage("Cliente não encontrado.");
        assertThatThrownBy(() -> servico.desbloquear(null))
                .isInstanceOf(NegocioException.class).hasMessage("Cliente não encontrado.");
        assertThat(ana.isAtivo()).isTrue();
        servico.bloquear(ana.getId(), "x".repeat(500));
        assertThat(ana.getMotivoBloqueio()).hasSize(500);
    }

    @Test
    void bloquearEDesbloquearExigemAPermissaoPropria() {
        entrarCom(CodigoPermissao.CLIENTE_VISUALIZAR);
        Cliente ana = cliente("Ana Souza", "ana@exemplo.com");
        when(clientes.buscarParaBloqueio(ana.getId())).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> servico.bloquear(ana.getId(), "Motivo")).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.desbloquear(ana.getId())).isInstanceOf(AccessDeniedException.class);
        verify(clientes, never()).buscarParaBloqueio(any());
        assertThat(ana.isAtivo()).isTrue();
    }

    @Test
    void soAsColunasDoBloqueioSaoGravaveisESenhaNaoEMapeada() {
        List<String> gravaveis = Arrays.stream(Cliente.class.getDeclaredFields())
                .filter(campo -> campo.isAnnotationPresent(Column.class))
                .filter(campo -> campo.getAnnotation(Column.class).updatable())
                .map(Field::getName)
                .toList();
        List<String> todos = Arrays.stream(Cliente.class.getDeclaredFields()).map(Field::getName).toList();

        assertThat(gravaveis).containsExactlyInAnyOrder("ativo", "motivoBloqueio", "dataBloqueio", "usuarioBloqueio");
        assertThat(todos).noneMatch(nome -> nome.toLowerCase().contains("senha"));
        assertThat(Repository.class).isAssignableFrom(ClienteRepository.class);
        assertThat(Arrays.stream(ClienteRepository.class.getMethods()).map(Method::getName))
                .noneMatch(nome -> nome.startsWith("save") || nome.startsWith("persist"));
    }

    private static Usuario entrarCom(CodigoPermissao... codigos) {
        Usuario usuario = usuario(perfil(codigos));
        comoUsuario(usuario);
        return usuario;
    }
}
