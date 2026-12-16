package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class UsuarioLogado implements UserDetails {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String login;
    private final String nome;
    private final String tema;
    private final List<GrantedAuthority> autoridades;

    public UsuarioLogado(Usuario usuario, Collection<? extends GrantedAuthority> autoridades) {
        this.id = usuario.getId();
        this.login = usuario.getLogin();
        this.nome = usuario.getNome();
        this.tema = usuario.getTema();
        this.autoridades = List.copyOf(autoridades);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getTema() {
        return tema;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return autoridades;
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof UsuarioLogado usuario && Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    @Override
    public String toString() {
        return login;
    }
}
