package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.Map;

@Component
@RequestScope
@RequiredArgsConstructor
public class LoginBean {

    private static final Map<String, String> ERROS = Map.of(
            "credenciais", SegurancaConst.MENSAGEM_FALHA,
            "ocupado", SegurancaConst.MENSAGEM_OCUPADO);

    private final Acesso acesso;
    private String ultimoLogin;

    public String redirecionarSeAutenticado() {
        if (acesso.isAutenticado()) {
            return acesso.getPaginaDeEntrada() + "?faces-redirect=true";
        }
        return null;
    }

    public String getErro() {
        String erro = parametros().get("erro");
        if (erro == null) {
            return null;
        }
        return ERROS.getOrDefault(erro, SegurancaConst.MENSAGEM_FALHA);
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
            ultimoLogin = "";
            if (valor instanceof String login) {
                ultimoLogin = login;
            }
        }
        return ultimoLogin;
    }

    private static Map<String, String> parametros() {
        return FacesContext.getCurrentInstance().getExternalContext().getRequestParameterMap();
    }
}
