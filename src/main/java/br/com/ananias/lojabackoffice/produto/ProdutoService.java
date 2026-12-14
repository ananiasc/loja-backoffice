package br.com.ananias.lojabackoffice.produto;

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

    public ProdutoService() {
        salvar(new Produto(null, "Teclado mecânico", new BigDecimal("349.90"), 12));
        salvar(new Produto(null, "Mouse sem fio", new BigDecimal("129.00"), 30));
        salvar(new Produto(null, "Monitor 27 polegadas", new BigDecimal("1599.00"), 5));
    }

    public List<Produto> listar() {
        return produtos.values().stream()
                .sorted(Comparator.comparing(Produto::getId))
                .map(Produto::copiar)
                .toList();
    }

    public Produto salvar(Produto produto) {
        Produto salvo = produto.copiar();
        if (salvo.getId() == null) {
            salvo.setId(sequencia.incrementAndGet());
        }
        produtos.put(salvo.getId(), salvo);
        return salvo.copiar();
    }

    public void excluir(Long id) {
        produtos.remove(id);
    }
}
