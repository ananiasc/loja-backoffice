package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO;
import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.model.Secao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SecaoRepository extends JpaRepository<Secao, Long>, JpaSpecificationExecutor<Secao> {

    boolean existsBySlug(String slug);

    boolean existsByTipo(TipoSecao tipo);

    @Query("""
            select distinct s
            from Secao s
            left join fetch s.itens i
            left join fetch i.produto
            where s.id = :id
            """)
    Optional<Secao> buscarComItens(@Param("id") Long id);

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO(i.secao.id, count(i))
            from SecaoProduto i
            where i.secao.id in :secoes
            group by i.secao.id
            """)
    List<QuantidadeDeProdutosDTO> contarProdutos(@Param("secoes") Collection<Long> secoes);

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO(p, c)
            from SecaoProduto i
            join i.produto p
            join p.categoria c
            where i.secao.id = :secao
            order by i.ordem, i.id
            """)
    List<ProdutoDaSecaoDTO> listarProdutos(@Param("secao") Long secao);
}
