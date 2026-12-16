package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.Produto;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class ProdutoDaSecaoDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String categoria;
    private final boolean disponivel;

    public ProdutoDaSecaoDTO(Produto produto, Categoria categoria) {
        this.id = produto.getId();
        this.nome = produto.getNome();
        this.categoria = categoria.getNome();
        this.disponivel = produto.isAtivo() && categoria.isAtivo();
    }

    public String getRotulo() {
        return nome + " — " + categoria;
    }
}
