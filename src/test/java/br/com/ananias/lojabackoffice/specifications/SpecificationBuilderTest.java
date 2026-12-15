package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.model.Usuario;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SpecificationBuilderTest {

    private static final char ESCAPE = '\\';

    @Mock
    private Root<Usuario> root;

    @Mock
    private CriteriaBuilder cb;

    @Mock
    private CriteriaQuery<?> consulta;

    @Mock
    private Path<String> caminho;

    @Mock
    private Expression<String> minusculo;

    @Mock
    private Predicate condicao;

    @Mock
    private Predicate tudo;

    @Mock
    private Predicate nada;

    @BeforeEach
    void montar() {
        when(root.<String>get(anyString())).thenReturn(caminho);
        when(caminho.<String>get(anyString())).thenReturn(caminho);
        when(cb.lower(any())).thenReturn(minusculo);
        when(cb.conjunction()).thenReturn(tudo);
        when(cb.disjunction()).thenReturn(nada);
    }

    @Test
    void cadaWhereIgnoraValorNuloOuVazio() {
        Predicate resultado = SpecificationBuilder.create(root, cb)
                .whereEqual("login", null)
                .whereNotEqual("login", null)
                .whereLike("login", null)
                .whereLike("login", "  ")
                .whereIlike("nome", "")
                .whereIlike("nome", null, MatchMode.START)
                .whereIn("id", List.of())
                .whereNotIn("id", null)
                .whereBetween("id", null, null)
                .whereGreaterThan("id", null)
                .whereTrue(null)
                .whereFalse(null)
                .build();

        assertThat(resultado).isSameAs(tudo);
        verify(cb).conjunction();
        verifyNoMoreInteractions(cb);
    }

    @Test
    void ilikeUsaMinusculasEEscapaOsCuringasDigitados() {
        SpecificationBuilder.create(root, cb).whereIlike("login", "  AB_c%\\  ").build();

        verify(root).get("login");
        verify(cb).like(minusculo, "%ab\\_c\\%\\\\%", ESCAPE);
    }

    @Test
    void likeMantemAsMaiusculasERespeitaOModo() {
        SpecificationBuilder.create(root, cb).whereLike("login", "Ab", MatchMode.START).build();

        verify(cb).like(caminho, "Ab%", ESCAPE);
        assertThat(MatchMode.END.toPattern("a_b")).isEqualTo("%a\\_b");
        assertThat(MatchMode.EXACT.toPattern("100%")).isEqualTo("100\\%");
        assertThat(MatchMode.ANYWHERE.toPattern("x")).isEqualTo("%x%");
    }

    @Test
    void buildOrSemCondicaoNaoTrazNadaEBuildTrazTudo() {
        assertThat(SpecificationBuilder.create(root, cb).buildOr()).isSameAs(nada);
        assertThat(SpecificationBuilder.create(root, cb).build()).isSameAs(tudo);
    }

    @Test
    void campoComPontoNavegaPeloCaminho() {
        SpecificationBuilder.create(root, cb).whereEqual("perfis.nome", "Vendas").build();

        verify(root).get("perfis");
        verify(caminho).get("nome");
        verify(cb).equal(caminho, "Vendas");
    }

    @Test
    void usuariosLogadosFiltramPelosLoginsComSessaoENomeELoginSemDiferenciarMaiusculas() {
        when(caminho.in(List.of("maria", "joao"))).thenReturn(condicao);
        UsuarioLogadoFiltroDTO filtro = new UsuarioLogadoFiltroDTO();
        filtro.setNome("Maria");
        filtro.setLogin("MARIA");

        UsuarioLogadoSpecification.build(List.of("maria", "joao"), filtro).toPredicate(root, consulta, cb);

        verify(caminho).in(List.of("maria", "joao"));
        verify(root).get("nome");
        verify(cb, times(2)).like(minusculo, "%maria%", ESCAPE);
    }
}
