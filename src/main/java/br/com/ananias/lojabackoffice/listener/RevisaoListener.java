package br.com.ananias.lojabackoffice.listener;

import br.com.ananias.lojabackoffice.model.Revisao;
import br.com.ananias.lojabackoffice.security.Pagina;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class RevisaoListener implements RevisionListener {

    @Override
    public void newRevision(Object entidade) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (Pagina.autenticado(autenticacao) && autenticacao.getPrincipal() instanceof UsuarioLogado usuario) {
            ((Revisao) entidade).setLogin(usuario.getUsername());
        }
    }
}
