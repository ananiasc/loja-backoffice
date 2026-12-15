package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.util.matcher.RequestMatcher;

public final class RequisicaoFacesMatcher implements RequestMatcher {

    private static final String CABECALHO_FACES = "Faces-Request";
    private static final String PARAMETRO_VIEW_STATE = "jakarta.faces.ViewState";
    private static final String SUFIXO_FACES = ".xhtml";

    private final String urlLogin;

    public RequisicaoFacesMatcher(String urlLogin) {
        this.urlLogin = urlLogin;
    }

    @Override
    public boolean matches(HttpServletRequest requisicao) {
        String caminho = requisicao.getServletPath();
        if (!HttpMethod.POST.matches(requisicao.getMethod()) || caminho == null
                || !caminho.endsWith(SUFIXO_FACES) || caminho.equals(urlLogin)) {
            return false;
        }
        return requisicao.getHeader(CABECALHO_FACES) != null
                || requisicao.getParameter(PARAMETRO_VIEW_STATE) != null;
    }
}
