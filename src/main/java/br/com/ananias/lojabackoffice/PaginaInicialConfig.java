package br.com.ananias.lojabackoffice;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration
public class PaginaInicialConfig {

    @Bean
    ServletRegistrationBean<HttpServlet> paginaInicial() {
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
                resp.sendRedirect(req.getContextPath() + "/app/inicio.xhtml");
            }
        };
        return new ServletRegistrationBean<>(servlet, "");
    }
}
