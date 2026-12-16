package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Produto;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Getter
public class ProdutoListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String categoria;
    private final BigDecimal preco;
    private final Integer estoque;
    private final boolean ativo;

    public ProdutoListaDTO(Produto produto) {
        this.id = produto.getId();
        this.nome = produto.getNome();
        this.categoria = produto.getCategoria().getNome();
        this.preco = produto.getPreco();
        this.estoque = produto.getEstoque();
        this.ativo = produto.isAtivo();
    }
}
