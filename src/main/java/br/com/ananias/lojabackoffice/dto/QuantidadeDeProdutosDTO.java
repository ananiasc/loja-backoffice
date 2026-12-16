package br.com.ananias.lojabackoffice.dto;

import lombok.Getter;

@Getter
public class QuantidadeDeProdutosDTO {

    private final Long id;
    private final long quantidade;

    public QuantidadeDeProdutosDTO(Long id, long quantidade) {
        this.id = id;
        this.quantidade = quantidade;
    }
}
