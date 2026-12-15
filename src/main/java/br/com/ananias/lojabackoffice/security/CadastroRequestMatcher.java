package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.function.Predicate;

public final class CadastroRequestMatcher implements RequestMatcher {

    public static final String PARAMETRO_ID = "id";

    private final String caminho;
    private final Predicate<HttpServletRequest> modo;

    private CadastroRequestMatcher(String caminho, Predicate<HttpServletRequest> modo) {
        this.caminho = caminho;
        this.modo = modo;
    }

    public static CadastroRequestMatcher inclusao(Pagina pagina) {
        return new CadastroRequestMatcher(pagina.getCaminho(), requisicao -> !temId(requisicao));
    }

    public static CadastroRequestMatcher alteracao(Pagina pagina) {
        return new CadastroRequestMatcher(pagina.getCaminho(), CadastroRequestMatcher::temId);
    }

    @Override
    public boolean matches(HttpServletRequest requisicao) {
        return !HttpMethod.POST.matches(requisicao.getMethod())
                && caminho.equals(caminhoDa(requisicao))
                && modo.test(requisicao);
    }

    private static boolean temId(HttpServletRequest requisicao) {
        String id = requisicao.getParameter(PARAMETRO_ID);
        return id != null && !id.isBlank();
    }

    private static String caminhoDa(HttpServletRequest requisicao) {
        String pathInfo = requisicao.getPathInfo();
        return pathInfo == null ? requisicao.getServletPath() : requisicao.getServletPath() + pathInfo;
    }
}
