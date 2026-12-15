package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serializable;
import java.util.List;

@Component
@SessionScope
public class TemaBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final List<String> TEMAS = List.of(
            "aura-light-emerald",
            "aura-dark-emerald",
            "saga-blue",
            "arya-blue",
            "vela-blue",
            "bootstrap4-blue-light",
            "bootstrap4-blue-dark",
            "bootstrap4-purple-light",
            "bootstrap4-purple-dark",
            "material-indigo-light",
            "material-indigo-dark",
            "material-deeppurple-light",
            "material-deeppurple-dark",
            "material-compact-indigo-light",
            "material-compact-indigo-dark",
            "material-compact-deeppurple-light",
            "material-compact-deeppurple-dark",
            "nova-light",
            "nova-dark",
            "nova-colored",
            "luna-amber",
            "luna-blue",
            "luna-green",
            "luna-pink");

    private String tema = TEMAS.getFirst();

    private final transient Acesso acesso;

    public TemaBean(Acesso acesso) {
        this.acesso = acesso;
    }

    public String aplicar() {
        acesso.exigir(CodigoPermissao.APARENCIA_ALTERAR);
        return "/app/aparencia?faces-redirect=true";
    }

    public List<String> getTemas() {
        return TEMAS;
    }

    public String getTema() {
        return tema;
    }

    public void setTema(String tema) {
        if (TEMAS.contains(tema)) {
            this.tema = tema;
        }
    }
}
