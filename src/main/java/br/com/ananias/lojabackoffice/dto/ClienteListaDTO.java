package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Cliente;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;

@Getter
public class ClienteListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String email;
    private final Instant criadoEm;
    private final boolean ativo;

    public ClienteListaDTO(Cliente cliente) {
        this.id = cliente.getId();
        this.nome = cliente.getNome();
        this.email = cliente.getEmail();
        this.criadoEm = cliente.getCriadoEm();
        this.ativo = cliente.isAtivo();
    }

    public Date getDataDeCadastro() {
        if (criadoEm == null) {
            return null;
        }
        return Date.from(criadoEm);
    }
}
