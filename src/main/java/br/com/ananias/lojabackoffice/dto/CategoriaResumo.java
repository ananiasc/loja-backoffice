package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Categoria;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;

@Getter
public class CategoriaResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String slug;
    private final boolean ativo;
    private final long quantidadeDeProdutos;
    private final Instant inclusao;
    private final Instant alteracao;

    public CategoriaResumo(Categoria categoria, long quantidadeDeProdutos) {
        this.id = categoria.getId();
        this.nome = categoria.getNome();
        this.slug = categoria.getSlug();
        this.ativo = categoria.isAtivo();
        this.quantidadeDeProdutos = quantidadeDeProdutos;
        this.inclusao = categoria.getDataInclusao();
        this.alteracao = categoria.getDataAlteracao();
    }

    public Date getDataInclusao() {
        if (inclusao == null) {
            return null;
        }
        return Date.from(inclusao);
    }

    public Date getDataAlteracao() {
        if (alteracao == null) {
            return null;
        }
        return Date.from(alteracao);
    }
}
