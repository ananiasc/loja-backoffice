package br.com.ananias.lojabackoffice.dto;

import lombok.Getter;

@Getter
public class QuantidadeDeProdutosDTO {

    private final Long categoriaId;
    private final long quantidade;

    public QuantidadeDeProdutosDTO(Long categoriaId, long quantidade) {
        this.categoriaId = categoriaId;
        this.quantidade = quantidade;
    }
}
