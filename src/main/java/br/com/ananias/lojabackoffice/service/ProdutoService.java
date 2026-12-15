package br.com.ananias.lojabackoffice.service;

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
        return produtos.values().stream()
                .sorted(Comparator.comparing(Produto::getId))
                .map(Produto::copiar)
                .toList();
    }

    public Produto salvar(Produto produto) {
        acesso.exigir(produto.getId() == null ? CodigoPermissao.PRODUTO_INCLUIR : CodigoPermissao.PRODUTO_ALTERAR);
        return gravar(produto);
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_EXCLUIR);
        produtos.remove(id);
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
