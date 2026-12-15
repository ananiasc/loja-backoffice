package br.com.ananias.lojabackoffice.dto;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@EqualsAndHashCode
public class ItemDePermissao implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String codigo;
    private final String nome;

    public ItemDePermissao(String codigo, String nome) {
        this.codigo = codigo;
        this.nome = nome;
    }
}
