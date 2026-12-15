package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

@Getter
public class UsuarioListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String login;
    private final String nome;
    private final boolean ativo;
    private final List<String> perfis;

    public UsuarioListaDTO(Usuario usuario) {
        this.id = usuario.getId();
        this.login = usuario.getLogin();
        this.nome = usuario.getNome();
        this.ativo = usuario.isAtivo();
        this.perfis = usuario.getPerfis().stream().map(Perfil::getNome)
                .sorted(Comparator.comparing(String::toLowerCase)).toList();
    }
}
