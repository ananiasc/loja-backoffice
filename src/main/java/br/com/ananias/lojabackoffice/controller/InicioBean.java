package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.lazy.EstoqueBaixoLazyDataModel;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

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
    private long totalProdutos;
    @Getter
    private long itensEmEstoque;
    @Getter
    private BigDecimal valorEmEstoque = BigDecimal.ZERO;

    @PostConstruct
    public void iniciar() {
        totalProdutos = servico.totalDeProdutos();
        itensEmEstoque = servico.itensEmEstoque();
        valorEmEstoque = servico.valorEmEstoque();
        estoqueBaixo.setFiltro(new EstoqueBaixoFiltroDTO());
    }
}
