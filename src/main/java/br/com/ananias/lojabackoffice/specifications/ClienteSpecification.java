package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.model.Cliente;
import org.springframework.data.jpa.domain.Specification;

public final class ClienteSpecification {

    private ClienteSpecification() {
    }

    public static Specification<Cliente> build(ClienteFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> SpecificationBuilder.create(root, criteriaBuilder)
                .whereIlike("nome", filtro.getNome())
                .whereIlike("email", filtro.getEmail())
                .whereEqual("ativo", filtro.getAtivo())
                .build();
    }
}
