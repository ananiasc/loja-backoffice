package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ProdutoService {

    private final Map<Long, Produto> produtos = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    private final Acesso acesso;

    public ProdutoService(Acesso acesso) {
        this.acesso = acesso;
        gravar(new Produto(null, "Teclado mecânico", new BigDecimal("349.90"), 12));
        gravar(new Produto(null, "Mouse sem fio", new BigDecimal("129.00"), 30));
        gravar(new Produto(null, "Monitor 27 polegadas", new BigDecimal("1599.00"), 5));
    }

    public List<Produto> listar() {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return copias();
    }

    public List<Produto> listarParaOInicio() {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return copias();
    }

    private List<Produto> copias() {
        return produtos.values().stream()
                .sorted(Comparator.comparing(Produto::getId))
                .map(Produto::copiar)
                .toList();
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
        return gravar(novo);
    }

    public Produto alterar(Produto produto) {
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
        encontrar(produto.getId());
        return gravar(produto);
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_EXCLUIR);
        encontrar(id);
        produtos.remove(id);
    }

    private Produto encontrar(Long id) {
        if (id == null || !produtos.containsKey(id)) {
            throw new NegocioException("Produto não encontrado.");
        }
        return produtos.get(id);
    }

    private Produto gravar(Produto produto) {
        Produto salvo = produto.copiar();
        if (salvo.getId() == null) {
            salvo.setId(sequencia.incrementAndGet());
        }
        produtos.put(salvo.getId(), salvo);
        return salvo.copiar();
    }
}
