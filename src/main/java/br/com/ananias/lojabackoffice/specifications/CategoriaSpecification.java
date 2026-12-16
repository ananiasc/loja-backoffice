package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.model.Categoria;
import org.springframework.data.jpa.domain.Specification;

public final class CategoriaSpecification {

    private CategoriaSpecification() {
    }

    public static Specification<Categoria> build(CategoriaFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("nome", filtro.getNome())
                .whereEqual("ativo", filtro.getAtivo())
                .build();
    }
}
