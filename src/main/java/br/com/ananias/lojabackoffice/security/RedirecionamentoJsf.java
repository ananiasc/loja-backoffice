package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.RedirectStrategy;

import java.io.IOException;
import java.util.Locale;

public class RedirecionamentoJsf implements RedirectStrategy {

    @Override
    public void sendRedirect(HttpServletRequest requisicao, HttpServletResponse resposta, String url)
            throws IOException {
        String destino = resposta.encodeRedirectURL(requisicao.getContextPath() + url);
        if (ajax(requisicao)) {
            resposta.setContentType("text/xml;charset=UTF-8");
            resposta.getWriter().write("<?xml version=\"1.0\" encoding=\"UTF-8\"?><partial-response><redirect url=\""
                    + destino.replace("&", "&amp;").replace("\"", "&quot;") + "\"/></partial-response>");
        } else {
            resposta.sendRedirect(destino);
        }
    }

    public static boolean ajax(HttpServletRequest requisicao) {
        String cabecalho = requisicao.getHeader("Faces-Request");
        return cabecalho != null && cabecalho.toLowerCase(Locale.ROOT).contains("ajax");
    }
}
