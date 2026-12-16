package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Categoria;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class CategoriaListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String slug;
    private final boolean ativo;
    private final long quantidadeDeProdutos;

    public CategoriaListaDTO(Categoria categoria, long quantidadeDeProdutos) {
        this.id = categoria.getId();
        this.nome = categoria.getNome();
        this.slug = categoria.getSlug();
        this.ativo = categoria.isAtivo();
        this.quantidadeDeProdutos = quantidadeDeProdutos;
    }
}
