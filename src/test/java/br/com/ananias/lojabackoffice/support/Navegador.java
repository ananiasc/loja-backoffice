package br.com.ananias.lojabackoffice.support;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class Navegador {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");
    private static final Pattern VIEW_STATE =
            Pattern.compile("name=\"jakarta\\.faces\\.ViewState\"[^>]*value=\"([^\"]*)\"");

    private final int porta;
    private final HttpClient cliente;

    public Navegador(int porta) {
        this.porta = porta;
        this.cliente = HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public HttpResponse<String> abrir(String caminho) {
        return enviar(HttpRequest.newBuilder(endereco(caminho)).GET().build());
    }

    public HttpResponse<String> seguir(String caminho) {
        HttpResponse<String> resposta = abrir(caminho);
        for (int saltos = 0; saltos < 5 && resposta.statusCode() == 302; saltos++) {
            resposta = abrir(destino(resposta));
        }
        return resposta;
    }

    public HttpResponse<String> entrar(String login, String senha) {
        String pagina = abrir("/login.xhtml").body();
        return postar("/login.xhtml", Map.of("usuario", login, "senha", senha, "_csrf", csrf(pagina)));
    }

    public HttpResponse<String> entrarESeguir(String login, String senha) {
        HttpResponse<String> resposta = entrar(login, senha);
        assertThat(resposta.statusCode()).isEqualTo(302);
        return seguir(destino(resposta));
    }

    public HttpResponse<String> postar(String caminho, Map<String, String> campos) {
        return enviar(HttpRequest.newBuilder(endereco(caminho))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formulario(campos)))
                .build());
    }

    public HttpResponse<String> ajax(String caminho, Map<String, String> campos) {
        return enviar(HttpRequest.newBuilder(endereco(caminho))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Faces-Request", "partial/ajax")
                .POST(HttpRequest.BodyPublishers.ofString(formulario(campos)))
                .build());
    }

    public HttpResponse<String> acaoAjax(String caminho, String formulario, String botao, Map<String, String> campos) {
        String pagina = abrir(caminho).body();
        Map<String, String> todos = new LinkedHashMap<>();
        todos.put("jakarta.faces.partial.ajax", "true");
        todos.put("jakarta.faces.source", botao);
        todos.put("jakarta.faces.partial.execute", formulario);
        todos.put("jakarta.faces.partial.render", formulario);
        todos.put(botao, botao);
        todos.put(formulario, formulario);
        todos.putAll(campos);
        todos.put("jakarta.faces.ViewState", viewState(pagina));
        return ajax(caminho, todos);
    }

    public static String csrf(String html) {
        Matcher encontrado = CSRF.matcher(html);
        assertThat(encontrado.find()).as("token CSRF na página").isTrue();
        return encontrado.group(1);
    }

    public static String viewState(String html) {
        Matcher encontrado = VIEW_STATE.matcher(html);
        assertThat(encontrado.find()).as("ViewState na página").isTrue();
        return encontrado.group(1);
    }

    public static String destino(HttpResponse<String> resposta) {
        String local = resposta.headers().firstValue("Location").orElseThrow();
        URI uri = URI.create(local);
        return uri.getRawPath() + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
    }

    private HttpResponse<String> enviar(HttpRequest requisicao) {
        try {
            return cliente.send(requisicao, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private URI endereco(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }

    private static String formulario(Map<String, String> campos) {
        return campos.entrySet().stream()
                .map(campo -> codificar(campo.getKey()) + "=" + codificar(campo.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
