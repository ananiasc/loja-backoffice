package br.com.ananias.lojabackoffice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LojaBackofficeApplicationTest {

    private static final Pattern VIEW_STATE =
            Pattern.compile("name=\"jakarta\\.faces\\.ViewState\"[^>]*value=\"([^\"]*)\"");

    @Value("${local.server.port}")
    private int porta;

    private HttpClient cliente;

    @BeforeEach
    void abrirNavegador() {
        cliente = HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Test
    void semLoginVaiParaATelaDeLogin() throws Exception {
        assertThat(abrir("/").uri().getPath()).startsWith("/login.xhtml");
        assertThat(abrir("/app/produtos.xhtml").uri().getPath()).startsWith("/login.xhtml");
    }

    @Test
    void sessaoExpiradaEmAjaxRedirecionaParaOLogin() throws Exception {
        HttpRequest requisicao = HttpRequest.newBuilder(endereco("/app/produtos.xhtml"))
                .header("Faces-Request", "partial/ajax")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        assertThat(enviar(requisicao).body()).contains("<redirect url=\"/login.xhtml\"/>");
    }

    @Test
    void credenciaisVaziasNaoEntram() throws Exception {
        HttpResponse<String> resposta = entrar("", "");

        assertThat(resposta.uri().getPath()).startsWith("/login.xhtml");
        assertThat(resposta.body()).contains("Informe o usuário", "Informe a senha");
    }

    @Test
    void comLoginNavegaPelasTelas() throws Exception {
        HttpResponse<String> inicio = entrar("maria", "qualquer");

        assertThat(inicio.uri().getPath()).startsWith("/app/inicio.xhtml");
        assertThat(inicio.body()).contains("maria", "app-header", "app-menu", "app-footer",
                "primefaces-aura-light-emerald");
        assertThat(abrir("/app/produtos.xhtml").body()).contains("Teclado mecânico");
        assertThat(abrir("/app/aparencia.xhtml").body()).contains("material-indigo-light");
    }

    private HttpResponse<String> entrar(String usuario, String senha) throws Exception {
        Matcher viewState = VIEW_STATE.matcher(abrir("/login.xhtml").body());
        assertThat(viewState.find()).isTrue();

        String corpo = Map.of(
                        "login", "login",
                        "login:usuario", usuario,
                        "login:senha", senha,
                        "login:entrar", "",
                        "jakarta.faces.ViewState", viewState.group(1))
                .entrySet().stream()
                .map(campo -> codificar(campo.getKey()) + "=" + codificar(campo.getValue()))
                .collect(Collectors.joining("&"));

        return enviar(HttpRequest.newBuilder(endereco("/login.xhtml"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(corpo))
                .build());
    }

    private HttpResponse<String> abrir(String caminho) throws IOException, InterruptedException {
        return enviar(HttpRequest.newBuilder(endereco(caminho)).build());
    }

    private HttpResponse<String> enviar(HttpRequest requisicao) throws IOException, InterruptedException {
        return cliente.send(requisicao, HttpResponse.BodyHandlers.ofString());
    }

    private URI endereco(String caminho) {
        return URI.create("http://localhost:" + porta + caminho);
    }

    private String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
