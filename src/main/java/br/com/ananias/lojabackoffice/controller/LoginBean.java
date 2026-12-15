package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.Map;

@Component
@RequestScope
public class LoginBean {

    private static final Map<String, String> ERROS = Map.of(
            "credenciais", SegurancaConst.MENSAGEM_FALHA,
            "tentativas", SegurancaConst.MENSAGEM_MUITAS_TENTATIVAS,
            "ocupado", SegurancaConst.MENSAGEM_OCUPADO);

    private final Acesso acesso;
    private String ultimoLogin;

    public LoginBean(Acesso acesso) {
        this.acesso = acesso;
    }

    public String redirecionarSeAutenticado() {
        if (acesso.isAutenticado()) {
            return acesso.getPaginaDeEntrada() + "?faces-redirect=true";
        }
        return null;
    }

    public String getErro() {
        String erro = parametros().get("erro");
        return erro == null ? null : ERROS.getOrDefault(erro, SegurancaConst.MENSAGEM_FALHA);
    }

    public String getAviso() {
        Map<String, String> parametros = parametros();
        if (parametros.containsKey("saiu")) {
            return "Você saiu do painel.";
        }
        if (parametros.containsKey("expirou")) {
            return "Sua sessão expirou. Entre de novo.";
        }
        if (parametros.containsKey("encerrada")) {
            return "Sua sessão foi encerrada. Entre de novo.";
        }
        return null;
    }

    public String getUltimoLogin() {
        if (ultimoLogin == null) {
            ExternalContext externo = FacesContext.getCurrentInstance().getExternalContext();
            Object valor = externo.getSessionMap().remove(SegurancaConst.ATRIBUTO_ULTIMO_LOGIN);
            ultimoLogin = valor instanceof String login ? login : "";
        }
        return ultimoLogin;
    }

    private static Map<String, String> parametros() {
        return FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap();
    }
}
