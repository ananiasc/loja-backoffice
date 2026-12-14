package br.com.ananias.lojabackoffice.login;

import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
public class LoginBean {

    @NotBlank(message = "Informe o usuário")
    private String usuario;

    @NotBlank(message = "Informe a senha")
    private String senha;

    public String entrar() {
        ExternalContext contexto = FacesContext.getCurrentInstance().getExternalContext();
        contexto.getSession(true);
        ((HttpServletRequest) contexto.getRequest()).changeSessionId();
        contexto.getSessionMap().put(AutenticacaoFilter.USUARIO, usuario.trim());
        return "/app/inicio?faces-redirect=true";
    }

    public String sair() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login?faces-redirect=true";
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }
}
