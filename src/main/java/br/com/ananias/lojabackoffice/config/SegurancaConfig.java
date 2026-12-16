package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.security.AutorizacaoPaginas;
import br.com.ananias.lojabackoffice.security.CabecalhosSeguranca;
import br.com.ananias.lojabackoffice.security.RedirecionamentoJsf;
import br.com.ananias.lojabackoffice.security.RequisicaoFacesMatcher;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.login.AutenticadorLogin;
import br.com.ananias.lojabackoffice.security.login.FalhaLoginHandler;
import br.com.ananias.lojabackoffice.security.login.SucessoLoginHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.DelegatingAccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import java.time.Clock;
import java.util.LinkedHashMap;

@Configuration
@EnableWebSecurity
public class SegurancaConfig {

    private final RedirecionamentoJsf redirecionamento = new RedirecionamentoJsf();

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(SegurancaConst.CUSTO_BCRYPT);
    }

    @Bean
    Clock relogio() {
        return Clock.systemUTC();
    }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http, AutenticadorLogin autenticador, SessionRegistry registro,
                                  @Value("${server.servlet.session.cookie.name}") String cookieDaSessao)
            throws Exception {
        http.csrf(csrf -> csrf.ignoringRequestMatchers(new RequisicaoFacesMatcher(SegurancaConst.URL_LOGIN)))
                .headers(CabecalhosSeguranca::configurar)
                .authorizeHttpRequests(AutorizacaoPaginas::aplicar)
                .formLogin(login -> login
                        .loginPage(SegurancaConst.URL_LOGIN)
                        .loginProcessingUrl(SegurancaConst.URL_LOGIN)
                        .usernameParameter(SegurancaConst.PARAMETRO_USUARIO)
                        .passwordParameter(SegurancaConst.PARAMETRO_SENHA)
                        .successHandler(new SucessoLoginHandler())
                        .failureHandler(new FalhaLoginHandler()))
                .logout(logout -> logout
                        .logoutUrl(SegurancaConst.URL_LOGOUT)
                        .logoutSuccessUrl(SegurancaConst.URL_LOGIN + "?saiu=1")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies(cookieDaSessao))
                .rememberMe(lembrar -> lembrar.disable())
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .exceptionHandling(excecoes -> excecoes
                        .authenticationEntryPoint((requisicao, resposta, excecao) ->
                                redirecionamento.sendRedirect(requisicao, resposta, SegurancaConst.URL_LOGIN))
                        .accessDeniedHandler(acessoNegado()))
                .sessionManagement(sessao -> sessao
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixacao -> fixacao.migrateSession())
                        .invalidSessionStrategy((requisicao, resposta) -> {
                            requisicao.getSession();
                            redirecionamento.sendRedirect(requisicao, resposta,
                                    SegurancaConst.URL_LOGIN + "?expirou=1");
                        })
                        .sessionConcurrency(concorrencia -> concorrencia
                                .maximumSessions(1)
                                .sessionRegistry(registro)
                                .expiredSessionStrategy(evento -> redirecionamento.sendRedirect(evento.getRequest(),
                                        evento.getResponse(), SegurancaConst.URL_LOGIN + "?encerrada=1"))))
                .authenticationManager(autenticador);
        return http.build();
    }

    private AccessDeniedHandler acessoNegado() {
        LinkedHashMap<Class<? extends AccessDeniedException>, AccessDeniedHandler> porTipo = new LinkedHashMap<>();
        porTipo.put(CsrfException.class, (requisicao, resposta, excecao) ->
                redirecionamento.sendRedirect(requisicao, resposta, SegurancaConst.URL_LOGIN + "?expirou=1"));
        return new DelegatingAccessDeniedHandler(porTipo, (requisicao, resposta, excecao) ->
                redirecionamento.sendRedirect(requisicao, resposta, SegurancaConst.URL_ACESSO_NEGADO));
    }
}
