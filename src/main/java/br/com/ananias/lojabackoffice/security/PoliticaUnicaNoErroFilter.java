package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class PoliticaUnicaNoErroFilter implements Filter {

    @Override
    public void doFilter(ServletRequest requisicao, ServletResponse resposta, FilterChain cadeia)
            throws IOException, ServletException {
        cadeia.doFilter(requisicao, new RespostaComPoliticaUnica((HttpServletResponse) resposta));
    }
}
