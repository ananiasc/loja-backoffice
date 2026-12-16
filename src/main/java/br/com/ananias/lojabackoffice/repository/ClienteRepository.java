package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.dto.ClienteResumo;
import br.com.ananias.lojabackoffice.model.Cliente;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClienteRepository extends Repository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.ClienteResumo(c, u)
            from Cliente c
            left join Usuario u on u.id = c.usuarioBloqueio
            where c.id = :id
            """)
    Optional<ClienteResumo> detalhar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cliente c where c.id = :id")
    Optional<Cliente> buscarParaBloqueio(@Param("id") Long id);
}
