package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.model.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PerfilRepository extends JpaRepository<Perfil, Long>, JpaSpecificationExecutor<Perfil> {

    @Query("select distinct p from Perfil p left join fetch p.permissoes order by p.nome")
    List<Perfil> findAllComPermissoes();

    @Query("select p from Perfil p left join fetch p.permissoes where p.id = :id")
    Optional<Perfil> buscarComPermissoes(@Param("id") Long id);

    @Query("select count(p) > 0 from Perfil p where lower(p.nome) = lower(:nome) and (:id is null or p.id <> :id)")
    boolean existeNome(@Param("nome") String nome, @Param("id") Long id);

    Optional<Perfil> findFirstByAdministradorTrueOrderById();
}
