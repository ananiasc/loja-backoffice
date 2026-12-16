package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Estilo;
import br.com.ananias.lojabackoffice.service.ImagemService;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class EstiloListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final Integer ordem;
    private final String nome;
    private final String slug;
    private final String nomeDaImagem;
    private final boolean ativo;

    public EstiloListaDTO(Estilo estilo) {
        this.id = estilo.getId();
        this.ordem = estilo.getOrdem();
        this.nome = estilo.getNome();
        this.slug = estilo.getSlug();
        this.nomeDaImagem = ImagemService.nomeDe(estilo.getImagemUrl());
        this.ativo = estilo.isAtivo();
    }
}
