package br.com.ananias.lojabackoffice.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AcaoAjax {

    private static final Pattern NONCE = Pattern.compile("nonce=\"([^\"]+)\"");

    private String caminho;
    private String formulario;
    private String botao;
    private String viewState;
    private String nonce;
    private final Map<String, String> campos = new LinkedHashMap<>();

    public static AcaoAjax em(String caminho) {
        AcaoAjax acao = new AcaoAjax();
        acao.caminho = caminho;
        return acao;
    }

    public AcaoAjax botao(String formulario, String botao) {
        this.formulario = formulario;
        this.botao = botao;
        return this;
    }

    public AcaoAjax campo(String nome, String valor) {
        campos.put(nome, valor);
        return this;
    }

    public AcaoAjax daPagina(String html) {
        this.viewState = Navegador.viewState(html);
        Matcher encontrado = NONCE.matcher(html);
        if (encontrado.find()) {
            this.nonce = encontrado.group(1);
        }
        return this;
    }

    public String getCaminho() {
        return caminho;
    }

    public String getViewState() {
        return viewState;
    }

    public Map<String, String> corpo() {
        Map<String, String> todos = new LinkedHashMap<>();
        todos.put("jakarta.faces.partial.ajax", "true");
        todos.put("jakarta.faces.source", botao);
        todos.put("jakarta.faces.partial.execute", formulario);
        todos.put("jakarta.faces.partial.render", "@all");
        todos.put(botao, botao);
        todos.put(formulario, formulario);
        todos.putAll(campos);
        todos.put("jakarta.faces.ViewState", viewState);
        if (nonce != null) {
            todos.put("primefaces.nonce", nonce);
        }
        return todos;
    }
}
