package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.service.ImagemService;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

@Getter
public class ProdutoResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String descricao;
    private final String categoria;
    private final BigDecimal preco;
    private final BigDecimal precoOriginal;
    private final Integer estoque;
    private final boolean ativo;
    private final BigDecimal nota;
    private final String nomeDaImagem;
    private final Instant inclusao;
    private final Instant alteracao;

    public ProdutoResumo(Produto produto) {
        this.id = produto.getId();
        this.nome = produto.getNome();
        this.descricao = produto.getDescricao();
        this.categoria = produto.getCategoria().getNome();
        this.preco = produto.getPreco();
        this.precoOriginal = produto.getPrecoOriginal();
        this.estoque = produto.getEstoque();
        this.ativo = produto.isAtivo();
        this.nota = produto.getNota();
        this.nomeDaImagem = ImagemService.nomeDe(produto.getImagemUrl());
        this.inclusao = produto.getDataInclusao();
        this.alteracao = produto.getDataAlteracao();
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
