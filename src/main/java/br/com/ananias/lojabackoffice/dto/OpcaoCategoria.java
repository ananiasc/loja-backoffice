package br.com.ananias.lojabackoffice.dto;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class OpcaoCategoria implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;

    public OpcaoCategoria(Long id, String nome) {
        this.id = id;
        this.nome = nome;
    }
}
