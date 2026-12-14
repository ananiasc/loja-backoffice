package br.com.ananias.lojabackoffice.login;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class AutenticacaoFilter extends OncePerRequestFilter {

    public static final String USUARIO = "usuarioLogado";

    private static final String LOGIN = "/login.xhtml";
    private static final String INICIO = "/app/inicio.xhtml";
    private static final String RECURSOS = "/jakarta.faces.resource/";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getServletPath().startsWith(RECURSOS);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");

        boolean telaDeLogin = LOGIN.equals(request.getServletPath());
        boolean autenticado = estaAutenticado(request);

        if (!autenticado && !telaDeLogin) {
            redirecionar(request, response, LOGIN);
        } else if (autenticado && telaDeLogin) {
            redirecionar(request, response, INICIO);
        } else {
            chain.doFilter(request, response);
        }
    }

    private boolean estaAutenticado(HttpServletRequest request) {
        HttpSession sessao = request.getSession(false);
        return sessao != null && sessao.getAttribute(USUARIO) != null;
    }

    private void redirecionar(HttpServletRequest request, HttpServletResponse response, String pagina)
            throws IOException {
        String destino = request.getContextPath() + pagina;
        if ("partial/ajax".equals(request.getHeader("Faces-Request"))) {
            response.setContentType("text/xml;charset=UTF-8");
            response.getWriter().write("<?xml version=\"1.0\" encoding=\"UTF-8\"?><partial-response><redirect url=\""
                    + destino + "\"/></partial-response>");
        } else {
            response.sendRedirect(destino);
        }
    }
}
