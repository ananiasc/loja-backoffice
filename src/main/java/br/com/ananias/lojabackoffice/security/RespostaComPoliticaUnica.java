package br.com.ananias.lojabackoffice.security;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

public class RespostaComPoliticaUnica extends HttpServletResponseWrapper {

    private static final String CABECALHO_POLITICA = "Content-Security-Policy";

    public RespostaComPoliticaUnica(HttpServletResponse resposta) {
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
