package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.lazy.EstoqueBaixoLazyDataModel;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Component
@ViewScoped
@RequiredArgsConstructor
public class InicioBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ProdutoService servico;

    @Getter
    private final EstoqueBaixoLazyDataModel estoqueBaixo;
    @Getter
    private int totalProdutos;
    @Getter
    private int itensEmEstoque;
    @Getter
    private BigDecimal valorEmEstoque = BigDecimal.ZERO;

    @PostConstruct
    public void iniciar() {
        List<Produto> produtos = servico.listarParaOInicio();
        totalProdutos = produtos.size();
        itensEmEstoque = produtos.stream().mapToInt(Produto::getQuantidade).sum();
        valorEmEstoque = produtos.stream()
                .map(produto -> produto.getPreco().multiply(BigDecimal.valueOf(produto.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        estoqueBaixo.setFiltro(new EstoqueBaixoFiltroDTO());
    }
}
