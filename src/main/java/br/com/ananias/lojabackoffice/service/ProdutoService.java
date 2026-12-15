package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.BaseLazyFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Transactional
@RequiredArgsConstructor
public class ProdutoService {

    public static final int LIMITE_ESTOQUE_BAIXO = 5;

    private static final Comparator<Produto> POR_ID = Comparator.comparing(Produto::getId);
    private static final Map<String, Comparator<Produto>> ORDENACOES = Map.of(
            "nome", Comparator.comparing(Produto::getNome, String.CASE_INSENSITIVE_ORDER),
            "preco", Comparator.comparing(Produto::getPreco),
            "quantidade", Comparator.comparing(Produto::getQuantidade));

    private final Map<Long, Produto> produtos = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    private final Acesso acesso;

    @PostConstruct
    void cadastrarExemplos() {
        Produto teclado = exemplo("Teclado mecânico", "349.90");
        teclado.setQuantidade(12);
        gravar(teclado);
        Produto mouse = exemplo("Mouse sem fio", "129.00");
        mouse.setQuantidade(30);
        gravar(mouse);
        Produto monitor = exemplo("Monitor 27 polegadas", "1599.00");
        monitor.setQuantidade(5);
        gravar(monitor);
    }

    public Page<ProdutoListaDTO> buscaPaginada(ProdutoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return pagina(copias(), filtro);
    }

    public List<Produto> listarParaOInicio() {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return copias();
    }

    public Page<ProdutoListaDTO> buscaPaginadaDoEstoqueBaixo(EstoqueBaixoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return pagina(estoqueBaixo(), filtro);
    }

    public Produto detalhar(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return encontrar(id).copiar();
    }

    public Produto paraIncluir() {
        acesso.exigir(CodigoPermissao.PRODUTO_INCLUIR);
        return new Produto();
    }

    public Produto paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
        return encontrar(id).copiar();
    }

    public Produto incluir(Produto produto) {
        acesso.exigir(CodigoPermissao.PRODUTO_INCLUIR);
        Produto novo = produto.copiar();
        novo.setId(null);
        return gravar(novo).copiar();
    }

    public Produto alterar(Produto produto) {
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
        encontrar(produto.getId());
        return gravar(produto.copiar()).copiar();
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_EXCLUIR);
        encontrar(id);
        produtos.remove(id);
    }

    private List<Produto> copias() {
        return produtos.values().stream()
                .sorted(Comparator.comparing(Produto::getId))
                .map(Produto::copiar)
                .toList();
    }

    private List<Produto> estoqueBaixo() {
        return copias().stream()
                .filter(produto -> produto.getQuantidade() <= LIMITE_ESTOQUE_BAIXO)
                .toList();
    }

    private Produto encontrar(Long id) {
        if (id == null) {
            throw new NegocioException("Produto não encontrado.");
        }
        Produto produto = produtos.get(id);
        if (produto == null) {
            throw new NegocioException("Produto não encontrado.");
        }
        return produto;
    }

    private Produto gravar(Produto produto) {
        if (produto.getId() == null) {
            produto.setId(sequencia.incrementAndGet());
        }
        produtos.put(produto.getId(), produto);
        return produto;
    }

    private static Produto exemplo(String nome, String preco) {
        Produto produto = new Produto();
        produto.setNome(nome);
        produto.setPreco(new BigDecimal(preco));
        return produto;
    }

    private static Page<ProdutoListaDTO> pagina(List<Produto> lista, BaseLazyFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("id"));
        Pageable page = PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);
        List<ProdutoListaDTO> conteudo = lista.stream()
                .sorted(comparador(ordenacao))
                .skip(page.getOffset())
                .limit(page.getPageSize())
                .map(ProdutoListaDTO::new)
                .toList();
        return new PageImpl<>(conteudo, page, lista.size());
    }

    private static Comparator<Produto> comparador(Sort ordenacao) {
        Sort.Order ordem = ordenacao.stream().findFirst().orElse(null);
        if (ordem == null || !ORDENACOES.containsKey(ordem.getProperty())) {
            return POR_ID;
        }
        Comparator<Produto> doCampo = ORDENACOES.get(ordem.getProperty());
        if (ordem.isDescending()) {
            doCampo = doCampo.reversed();
        }
        return doCampo.thenComparing(POR_ID);
    }
}
