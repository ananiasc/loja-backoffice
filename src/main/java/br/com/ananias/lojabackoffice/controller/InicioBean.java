package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequestScope
public class InicioBean {

    private static final int LIMITE_ESTOQUE_BAIXO = 5;

    private final List<Produto> produtos;

    public InicioBean(ProdutoService service) {
        this.produtos = service.listarParaOInicio();
    }

    public int getTotalProdutos() {
        return produtos.size();
    }

    public int getItensEmEstoque() {
        return produtos.stream().mapToInt(Produto::getQuantidade).sum();
    }

    public BigDecimal getValorEmEstoque() {
        return produtos.stream()
                .map(produto -> produto.getPreco().multiply(BigDecimal.valueOf(produto.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<Produto> getEstoqueBaixo() {
        return produtos.stream()
                .filter(produto -> produto.getQuantidade() <= LIMITE_ESTOQUE_BAIXO)
                .toList();
    }
}
