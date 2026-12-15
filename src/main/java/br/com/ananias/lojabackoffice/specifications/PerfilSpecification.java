package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.model.Perfil;
import org.springframework.data.jpa.domain.Specification;

import java.util.Set;

public final class PerfilSpecification {

    private PerfilSpecification() {
    }

    public static Specification<Perfil> build(PerfilFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("nome", filtro.getNome())
                .build();
    }

    public static Specification<Perfil> foraDe(Set<Long> idsDePerfis) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereNotIn("id", idsDePerfis)
                .build();
    }
}
