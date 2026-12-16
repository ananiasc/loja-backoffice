package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Cliente;
import br.com.ananias.lojabackoffice.model.Usuario;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;

@Getter
public class ClienteResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final String email;
    private final boolean ativo;
    private final String motivoBloqueio;
    private final String bloqueadoPor;
    private final Instant criadoEm;
    private final Instant bloqueadoEm;

    public ClienteResumo(Cliente cliente, Usuario operador) {
        this.id = cliente.getId();
        this.nome = cliente.getNome();
        this.email = cliente.getEmail();
        this.ativo = cliente.isAtivo();
        this.motivoBloqueio = cliente.getMotivoBloqueio();
        this.criadoEm = cliente.getCriadoEm();
        this.bloqueadoEm = cliente.getDataBloqueio();
        this.bloqueadoPor = nomeDe(operador);
    }

    public Date getDataDeCadastro() {
        return paraData(criadoEm);
    }

    public Date getDataDoBloqueio() {
        return paraData(bloqueadoEm);
    }

    private static String nomeDe(Usuario operador) {
        if (operador == null) {
            return null;
        }
        return operador.getNome();
    }

    private static Date paraData(Instant instante) {
        if (instante == null) {
            return null;
        }
        return Date.from(instante);
    }
}
