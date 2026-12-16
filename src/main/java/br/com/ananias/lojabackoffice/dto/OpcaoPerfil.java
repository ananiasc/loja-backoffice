package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Perfil;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class OpcaoPerfil implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final boolean ativo;
    private final boolean administrador;

    public OpcaoPerfil(Perfil perfil) {
        this.id = perfil.getId();
        this.nome = perfil.getNome();
        this.ativo = perfil.isAtivo();
        this.administrador = perfil.isAdministrador();
    }

    public String getRotulo() {
        if (ativo) {
            return nome;
        }
        return nome + " (inativo)";
    }
}
