package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

@TesteDeIntegracao
class SpecificationBuilderTest {

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private Cenario cenario;

    @Test
    void cadaWhereIgnoraValorNuloOuVazio() {
        long total = usuarios.count();

        assertThat(contar(builder -> builder.whereEqual("login", null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereNotEqual("login", null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereLike("login", null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereLike("login", "  "))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereIlike("nome", ""))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereIlike("nome", null, MatchMode.START))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereIn("id", List.of()))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereNotIn("id", null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereBetween("id", null, null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereGreaterThan("id", null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereTrue(null))).isEqualTo(total);
        assertThat(contar(builder -> builder.whereFalse(null))).isEqualTo(total);
    }

    @Test
    void ilikeEscapaOsCuringasDigitados() {
        String marca = "esc" + UUID.randomUUID().toString().substring(0, 6);
        Usuario comum = cenario.usuario(marca + "ab", cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.usuario(marca + "_b", cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));

        assertThat(contar(builder -> builder.whereIlike("login", marca.toUpperCase()))).isEqualTo(2);
        assertThat(contar(builder -> builder.whereIlike("login", marca + "_b"))).isEqualTo(1);
        assertThat(contar(builder -> builder.whereIlike("login", marca + "%"))).isZero();
        assertThat(contar(builder -> builder.whereIlike("login", marca + "\\"))).isZero();
        assertThat(contar(builder -> builder.whereIlike("login", comum.getLogin(), MatchMode.EXACT))).isEqualTo(1);
        assertThat(contar(builder -> builder.whereIlike("login", marca, MatchMode.EXACT))).isZero();
        assertThat(contar(builder -> builder.whereLike("login", "b", MatchMode.END)
                .whereLike("login", marca, MatchMode.START))).isEqualTo(2);
    }

    @Test
    void buildOrSemCondicaoNaoTrazNadaEBuildTrazTudo() {
        assertThat(usuarios.count((Specification<Usuario>) (root, query, cb) ->
                SpecificationBuilder.create(root, cb).buildOr())).isZero();
        assertThat(contar(builder -> builder)).isEqualTo(usuarios.count());
    }

    private long contar(Function<SpecificationBuilder<Usuario>, SpecificationBuilder<Usuario>> condicoes) {
        return usuarios.count((Specification<Usuario>) (root, query, cb) ->
                condicoes.apply(SpecificationBuilder.create(root, cb)).build());
    }
}
