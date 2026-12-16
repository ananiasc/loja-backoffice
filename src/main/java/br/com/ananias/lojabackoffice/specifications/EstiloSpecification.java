package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.model.Estilo;
import org.springframework.data.jpa.domain.Specification;

public final class EstiloSpecification {

    private EstiloSpecification() {
    }

    public static Specification<Estilo> build(EstiloFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("nome", filtro.getNome())
                .whereEqual("ativo", filtro.getAtivo())
                .build();
    }
}
