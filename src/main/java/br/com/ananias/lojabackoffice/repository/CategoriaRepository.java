package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long>, JpaSpecificationExecutor<Categoria> {

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.OpcaoCategoria(c.id, c.nome)
            from Categoria c
            order by c.nome
            """)
    List<OpcaoCategoria> listarParaSelect();

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.OpcaoCategoria(c.id, c.nome)
            from Categoria c
            where c.ativo = true
            order by c.nome
            """)
    List<OpcaoCategoria> listarAtivasParaSelect();

    @Query("select count(c) > 0 from Categoria c where lower(c.nome) = lower(:nome) and (:id is null or c.id <> :id)")
    boolean existeNome(@Param("nome") String nome, @Param("id") Long id);

    boolean existsBySlug(String slug);
}
