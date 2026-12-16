package br.com.ananias.lojabackoffice.util.jsf;

import jakarta.faces.application.FacesMessage.Severity;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

public final class UtilMensagens {

    public static final String COMPONENTE_DO_MODAL = "modal";

    private UtilMensagens() {
    }

    public static void mensagemError(String mensagem) {
        FacesContext facesContext = FacesContext.getCurrentInstance();
        facesContext.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, mensagem, ""));
    }

    public static void mensagemInfo(String mensagem) {
        FacesContext facesContext = FacesContext.getCurrentInstance();
        facesContext.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, mensagem, ""));
    }

    public static void mensagemComponenteEspecifico(String componenteId, String mensagem, Severity severity) {
        FacesContext facesContext = FacesContext.getCurrentInstance();
        facesContext.addMessage(componenteId, new FacesMessage(severity, mensagem, ""));
    }
}
