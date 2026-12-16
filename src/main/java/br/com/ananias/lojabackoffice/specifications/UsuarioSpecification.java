package br.com.ananias.lojabackoffice.specifications;

import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.Set;

public final class UsuarioSpecification {

    private UsuarioSpecification() {
    }

    public static Specification<Usuario> build(UsuarioFiltroDTO filtro) {
        return (root, query, criteriaBuilder) -> {
            SpecificationBuilder<Usuario> builder = SpecificationBuilder.create(root, criteriaBuilder)
                    .whereEqual("ativo", filtro.getAtivo());
            if (!StringUtils.hasText(filtro.getTexto())) {
                return builder.build();
            }
            SpecificationBuilder<Usuario> texto = SpecificationBuilder.create(root, criteriaBuilder)
                    .whereIlike("login", filtro.getTexto())
                    .whereIlike("nome", filtro.getTexto());
            return criteriaBuilder.and(builder.build(), texto.buildOr());
        };
    }

    public static Specification<Usuario> semNenhumDosPerfis(Set<Long> idsDePerfis) {
        return (root, query, criteriaBuilder) -> {
            if (idsDePerfis.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            Subquery<Long> comPerfil = query.subquery(Long.class);
            Root<Usuario> outro = comPerfil.from(Usuario.class);
            Join<Usuario, Perfil> perfil = outro.join("perfis");
            comPerfil.select(outro.get("id"))
                    .where(criteriaBuilder.equal(outro.get("id"), root.get("id")), perfil.get("id").in(idsDePerfis));
            return criteriaBuilder.not(criteriaBuilder.exists(comPerfil));
        };
    }
}
