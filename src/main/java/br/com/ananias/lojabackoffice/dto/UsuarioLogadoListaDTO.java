package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Usuario;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Data
public class UsuarioLogadoListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private String login;
    private String nome;
    private int quantidadeDeSessoes;
    private Date ultimaRequisicao;
    private boolean atual;
    private boolean gerivel;

    public UsuarioLogadoListaDTO(Usuario usuario) {
        this.id = usuario.getId();
        this.login = usuario.getLogin();
        this.nome = usuario.getNome();
    }
}
