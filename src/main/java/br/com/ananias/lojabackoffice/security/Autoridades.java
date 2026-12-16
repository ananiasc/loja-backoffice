package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class Autoridades {

    private Autoridades() {
    }

    public static List<GrantedAuthority> de(Usuario usuario) {
        List<Perfil> ativos = usuario.getPerfis().stream().filter(Perfil::isAtivo).toList();
        boolean administrador = ativos.stream().anyMatch(Perfil::isAdministrador);
        Set<String> autoridades = new TreeSet<>();
        if (administrador) {
            autoridades.add(SegurancaConst.AUTORIDADE_ADMINISTRADOR);
            Arrays.stream(CodigoPermissao.values()).map(CodigoPermissao::getAutoridade).forEach(autoridades::add);
        } else {
            ativos.stream().flatMap(perfil -> perfil.codigos().stream())
                    .map(CodigoPermissao::autoridadeDe)
                    .forEach(autoridades::add);
        }
        return autoridades.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toUnmodifiableList());
    }

    public static boolean temPerfilAtivo(Usuario usuario) {
        return usuario.getPerfis().stream().anyMatch(Perfil::isAtivo);
    }
}
