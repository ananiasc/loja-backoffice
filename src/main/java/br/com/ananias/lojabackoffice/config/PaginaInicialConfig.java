package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.security.Pagina;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;

@Configuration
public class PaginaInicialConfig {

    @Bean
    ServletRegistrationBean<HttpServlet> paginaInicial() {
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
                Pagina entrada = Pagina.entradaDe(SecurityContextHolder.getContext().getAuthentication());
                resp.sendRedirect(req.getContextPath() + entrada.getCaminho());
            }
        };
        return new ServletRegistrationBean<>(servlet, "");
    }
}
