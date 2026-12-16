package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {

    Optional<Usuario> findByLogin(String login);

    boolean existsByLogin(String login);

    @Modifying
    @Query(value = "update backoffice.usuario set tema = :tema where id = :id", nativeQuery = true)
    int gravarTema(@Param("id") Long id, @Param("tema") String tema);

    @Query("select distinct u from Usuario u left join fetch u.perfis p left join fetch p.permissoes where u.id = :id")
    Optional<Usuario> buscarComPermissoes(@Param("id") Long id);

    @Query("select count(distinct u.id) from Usuario u join u.perfis p "
            + "where u.ativo = true and p.ativo = true and p.administrador = true")
    long contarAdministradoresAtivos();

    @Query("select u.id from Usuario u join u.perfis p where p.id = :perfil")
    List<Long> idsComPerfil(@Param("perfil") Long perfil);

    @Query("select count(u) > 0 from Usuario u join u.perfis p where p.id = :perfil")
    boolean existeComPerfil(@Param("perfil") Long perfil);
}
