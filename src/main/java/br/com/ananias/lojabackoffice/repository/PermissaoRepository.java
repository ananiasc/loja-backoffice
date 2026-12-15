package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.model.Permissao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface PermissaoRepository extends JpaRepository<Permissao, Long> {

    @Query("select p from Permissao p left join fetch p.pai order by p.ordem")
    List<Permissao> findAllComPai();

    List<Permissao> findByCodigoIn(Collection<String> codigos);
}
