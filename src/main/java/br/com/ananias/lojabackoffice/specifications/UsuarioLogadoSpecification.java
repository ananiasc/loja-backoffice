package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.model.Usuario;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;

public final class UsuarioLogadoSpecification {

    private UsuarioLogadoSpecification() {
    }

    public static Specification<Usuario> build(Collection<String> logins, UsuarioLogadoFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> {
            SpecificationBuilder<Usuario> builder = SpecificationBuilder.create(root, criteriaBuilder);
            builder.whereIn("login", logins);
            builder.whereIlike("nome", filtro.getNome());
            builder.whereIlike("login", filtro.getLogin());
            return builder.build();
        };
    }
}
