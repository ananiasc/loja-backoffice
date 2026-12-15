package br.com.ananias.lojabackoffice.util.jsf;

import jakarta.faces.context.FacesContext;

public final class FacesUtil {

    private FacesUtil() {
    }

    public static void validationFailed() {
        FacesContext.getCurrentInstance().validationFailed();
    }
}
