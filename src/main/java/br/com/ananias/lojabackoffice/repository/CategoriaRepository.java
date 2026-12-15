package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.OpcaoCategoria(c.id, c.nome)
            from Categoria c
            order by c.nome
            """)
    List<OpcaoCategoria> listarParaSelect();
}
