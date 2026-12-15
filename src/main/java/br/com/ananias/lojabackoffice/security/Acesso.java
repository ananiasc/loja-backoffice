package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component("acesso")
public class Acesso {

    public boolean tem(String codigo) {
        return tem(CodigoPermissao.valueOf(codigo));
    }

    public boolean tem(CodigoPermissao codigo) {
        Authentication autenticacao = autenticacao();
        return Pagina.administrador(autenticacao) || (Pagina.autenticado(autenticacao)
                && autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> codigo.getAutoridade().equals(autoridade.getAuthority())));
    }

    public boolean pagina(String nome) {
        return Pagina.valueOf(nome).permite(autenticacao());
    }

    public boolean isAdministrador() {
        return Pagina.administrador(autenticacao());
    }

    public boolean isAutenticado() {
        return Pagina.autenticado(autenticacao());
    }

    public String getPaginaDeEntrada() {
        return Pagina.entradaDe(autenticacao()).getCaminho();
    }

    public void exigir(CodigoPermissao codigo) {
        if (!tem(codigo)) {
            throw new AccessDeniedException("Sem a permissão " + codigo);
        }
    }

    public Optional<UsuarioLogado> usuario() {
        Authentication autenticacao = autenticacao();
        if (Pagina.autenticado(autenticacao) && autenticacao.getPrincipal() instanceof UsuarioLogado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    public UsuarioLogado exigirUsuario() {
        return usuario().orElseThrow(() -> new AccessDeniedException("Sem usuário autenticado"));
    }

    public String getNome() {
        return usuario().map(UsuarioLogado::getNome).orElse("");
    }

    public String getLogin() {
        return usuario().map(UsuarioLogado::getUsername).orElse("");
    }

    public Set<String> codigos() {
        Authentication autenticacao = autenticacao();
        if (!Pagina.autenticado(autenticacao)) {
            return Set.of();
        }
        return autenticacao.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridade -> autoridade.startsWith(SegurancaConst.PREFIXO_PAPEL))
                .map(autoridade -> autoridade.substring(SegurancaConst.PREFIXO_PAPEL.length()))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Authentication autenticacao() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
