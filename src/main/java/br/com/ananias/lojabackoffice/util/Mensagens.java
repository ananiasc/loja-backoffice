package br.com.ananias.lojabackoffice.util;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

public final class Mensagens {

    private Mensagens() {
    }

    public static void info(String mensagem) {
        adicionar(FacesMessage.SEVERITY_INFO, mensagem);
    }

    public static void erro(String mensagem) {
        adicionar(FacesMessage.SEVERITY_ERROR, mensagem);
        FacesContext.getCurrentInstance().validationFailed();
    }

    public static void manterAposRedirecionar() {
        FacesContext.getCurrentInstance().getExternalContext().getFlash().setKeepMessages(true);
    }

    private static void adicionar(FacesMessage.Severity gravidade, String mensagem) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(gravidade, mensagem, null));
    }
}
