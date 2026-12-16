package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO;
import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.model.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long>, JpaSpecificationExecutor<Produto> {

    @Override
    @EntityGraph(attributePaths = "categoria")
    Page<Produto> findAll(Specification<Produto> especificacao, Pageable paginacao);

    @Query("""
            select p
            from Produto p
            join fetch p.categoria
            where p.id = :id
            """)
    Optional<Produto> buscarComCategoria(@Param("id") Long id);

    boolean existsByImagemUrlEndingWith(String sufixo);

    boolean existsByCategoriaId(Long categoriaId);

    long countByCategoriaId(Long categoriaId);

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO(p.categoria.id, count(p))
            from Produto p
            where p.categoria.id in :categorias
            group by p.categoria.id
            """)
    List<QuantidadeDeProdutosDTO> contarPorCategoria(@Param("categorias") Collection<Long> categorias);

    @Query(value = """
            select string_agg(s.titulo, ', ' order by s.ordem, s.id)
            from public.secao_produto sp
            join public.secao s on s.id = sp.secao_id
            where sp.produto_id = :id
            """, nativeQuery = true)
    Optional<String> secoesDoProduto(@Param("id") Long id);

    @Query("""
            select p
            from Produto p
            join fetch p.categoria
            where p.id in :ids
            """)
    List<Produto> buscarComCategoria(@Param("ids") Collection<Long> ids);

    @Query("""
            select new br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO(p, c)
            from Produto p
            join p.categoria c
            where (p.ativo = true and c.ativo = true)
               or p.id in (select i.produto.id from SecaoProduto i where i.secao.id = :secao)
            order by p.nome, p.id
            """)
    List<ProdutoDaSecaoDTO> listarParaSecao(@Param("secao") Long secao);

    @Query("""
            select coalesce(sum(p.estoque), 0)
            from Produto p
            """)
    long somarEstoque();

    @Query("""
            select coalesce(sum(p.preco * p.estoque), 0)
            from Produto p
            """)
    BigDecimal somarValorEmEstoque();
}
