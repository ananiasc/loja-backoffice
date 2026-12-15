package br.com.ananias.lojabackoffice.dto;

import java.io.Serial;
import java.io.Serializable;

public class OpcaoPerfil implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final boolean ativo;
    private final boolean administrador;

    public OpcaoPerfil(Long id, String nome, boolean ativo, boolean administrador) {
        this.id = id;
        this.nome = nome;
        this.ativo = ativo;
        this.administrador = administrador;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getRotulo() {
        return nome + (ativo ? "" : " (inativo)");
    }

    public boolean isAtivo() {
        return ativo;
    }

    public boolean isAdministrador() {
        return administrador;
    }
}
