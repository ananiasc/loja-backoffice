package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class Concessao {

    private final Acesso acesso;

    public Concessao(Acesso acesso) {
        this.acesso = acesso;
    }

    public Set<String> codigosConcediveis() {
        if (acesso.isAdministrador()) {
            return Arrays.stream(CodigoPermissao.values()).map(Enum::name).collect(Collectors.toUnmodifiableSet());
        }
        return acesso.codigos();
    }

    public boolean podeConceder(Collection<String> codigos) {
        return codigosConcediveis().containsAll(codigos);
    }

    public boolean podeGerir(Perfil perfil) {
        return acesso.isAdministrador() || (!perfil.isAdministrador() && podeConceder(perfil.codigos()));
    }

    public boolean podeGerir(Usuario usuario) {
        return acesso.isAdministrador() || usuario.getPerfis().stream().allMatch(this::podeGerir);
    }
}
