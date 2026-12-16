package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Estilo;
import br.com.ananias.lojabackoffice.service.ImagemService;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;

@Getter
public class EstiloResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String slug;
    private final Integer ordem;
    private final boolean ativo;
    private final String nomeDaImagem;
    private final Instant inclusao;
    private final Instant alteracao;

    public EstiloResumo(Estilo estilo) {
        this.id = estilo.getId();
        this.nome = estilo.getNome();
        this.slug = estilo.getSlug();
        this.ordem = estilo.getOrdem();
        this.ativo = estilo.isAtivo();
        this.nomeDaImagem = ImagemService.nomeDe(estilo.getImagemUrl());
        this.inclusao = estilo.getDataInclusao();
        this.alteracao = estilo.getDataAlteracao();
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
