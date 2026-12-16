package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.model.Estilo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EstiloRepository extends JpaRepository<Estilo, Long>, JpaSpecificationExecutor<Estilo> {

    @Query("select count(e) > 0 from Estilo e where lower(e.nome) = lower(:nome) and (:id is null or e.id <> :id)")
    boolean existeNome(@Param("nome") String nome, @Param("id") Long id);

    boolean existsBySlug(String slug);

    boolean existsByImagemUrlEndingWith(String sufixo);
}
