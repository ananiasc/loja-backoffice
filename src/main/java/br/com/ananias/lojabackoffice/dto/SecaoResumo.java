package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.model.Secao;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Getter
public class SecaoResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final Integer ordem;
    private final String titulo;
    private final String slug;
    private final TipoSecao tipo;
    private final boolean ativa;
    private final List<ProdutoDaSecaoDTO> produtos;
    private final Instant inclusao;
    private final Instant alteracao;

    public SecaoResumo(Secao secao, List<ProdutoDaSecaoDTO> produtos) {
        this.id = secao.getId();
        this.ordem = secao.getOrdem();
        this.titulo = secao.getTitulo();
        this.slug = secao.getSlug();
        this.tipo = secao.getTipo();
        this.ativa = secao.isAtiva();
        this.produtos = List.copyOf(produtos);
        this.inclusao = secao.getDataInclusao();
        this.alteracao = secao.getDataAlteracao();
    }

    public boolean isDeProdutos() {
        return tipo.isProdutos();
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
