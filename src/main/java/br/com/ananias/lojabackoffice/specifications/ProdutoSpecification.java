package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.model.Produto;
import org.springframework.data.jpa.domain.Specification;

public final class ProdutoSpecification {

    private ProdutoSpecification() {
    }

    public static Specification<Produto> build(ProdutoFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("nome", filtro.getNome())
                .whereEqual("categoria.id", filtro.getCategoriaId())
                .whereEqual("ativo", filtro.getAtivo())
                .build();
    }

    public static Specification<Produto> estoqueAte(int limite) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereEqual("ativo", Boolean.TRUE)
                .whereBetween("estoque", null, limite)
                .build();
    }
}
