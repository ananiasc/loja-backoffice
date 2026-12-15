package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.io.IOException;

public class PoliticaUnicaNoErroFilter implements Filter {

    private static final String CABECALHO_POLITICA = "Content-Security-Policy";

    @Override
    public void doFilter(ServletRequest requisicao, ServletResponse resposta, FilterChain cadeia)
            throws IOException, ServletException {
        cadeia.doFilter(requisicao, new RespostaComPoliticaUnica((HttpServletResponse) resposta));
    }

    private static final class RespostaComPoliticaUnica extends HttpServletResponseWrapper {

        RespostaComPoliticaUnica(HttpServletResponse resposta) {
            super(resposta);
        }

        @Override
        public void addHeader(String nome, String valor) {
            if (CABECALHO_POLITICA.equalsIgnoreCase(nome)) {
                super.setHeader(nome, valor);
                return;
            }
            super.addHeader(nome, valor);
        }
    }
}
