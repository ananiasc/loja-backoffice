package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.security.CabecalhosSeguranca;
import br.com.ananias.lojabackoffice.security.PoliticaUnicaNoErroFilter;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.web.error.ErrorPage;
import org.springframework.boot.web.error.ErrorPageRegistrar;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import java.util.EnumSet;

@Configuration
public class JsfConfig {

    @Bean
    FilterRegistrationBean<PoliticaUnicaNoErroFilter> politicaUnicaNoErro() {
        FilterRegistrationBean<PoliticaUnicaNoErroFilter> registro =
                new FilterRegistrationBean<>(new PoliticaUnicaNoErroFilter());
        registro.setDispatcherTypes(EnumSet.of(DispatcherType.ERROR));
        registro.addUrlPatterns("/*");
        registro.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registro;
    }

    @Bean
    ServletContextInitializer parametrosDoFaces() {
        return contexto -> {
            contexto.setInitParameter("primefaces.CSP_POLICY", CabecalhosSeguranca.CONTENT_SECURITY_POLICY);
            contexto.setInitParameter("jakarta.faces.INTERPRET_EMPTY_STRING_SUBMITTED_VALUES_AS_NULL", "true");
        };
    }

    @Bean
    ErrorPageRegistrar paginasDeErro() {
        return registro -> registro.addErrorPages(new ErrorPage(SegurancaConst.URL_ERRO));
    }
}
