package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.model.Secao;
import org.springframework.data.jpa.domain.Specification;

public final class SecaoSpecification {

    private SecaoSpecification() {
    }

    public static Specification<Secao> build(SecaoFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("titulo", filtro.getTitulo())
                .whereEqual("tipo", filtro.getTipo())
                .whereEqual("ativa", filtro.getAtiva())
                .build();
    }
}
