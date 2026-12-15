package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import jakarta.servlet.DispatcherType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

public final class AutorizacaoPaginas {

    public static final String[] CAMINHOS_NEGADOS = {
            "/template/**",
            "/fragmentos/**",
            "/resources/**",
            "/WEB-INF/**",
            "/META-INF/**"
    };

    public static final String[] CAMINHOS_PUBLICOS = {
            SegurancaConst.URL_LOGIN,
            SegurancaConst.URL_ACESSO_NEGADO,
            SegurancaConst.URL_ERRO,
            "/jakarta.faces.resource/**",
            "/actuator/health"
    };

    private AutorizacaoPaginas() {
    }

    public static void aplicar(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorizacao) {
        autorizacao.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
        autorizacao.requestMatchers(CAMINHOS_NEGADOS).denyAll();
        autorizacao.requestMatchers(CAMINHOS_PUBLICOS).permitAll();

        autorizacao.requestMatchers(CadastroRequestMatcher.inclusao(Pagina.CADASTRO_USUARIO))
                .access(exige(CodigoPermissao.USUARIO_INCLUIR));
        autorizacao.requestMatchers(CadastroRequestMatcher.alteracao(Pagina.CADASTRO_USUARIO))
                .access(exige(CodigoPermissao.USUARIO_ALTERAR));
        autorizacao.requestMatchers(CadastroRequestMatcher.inclusao(Pagina.CADASTRO_PERFIL))
                .access(exige(CodigoPermissao.PERFIL_INCLUIR));
        autorizacao.requestMatchers(CadastroRequestMatcher.alteracao(Pagina.CADASTRO_PERFIL))
                .access(exige(CodigoPermissao.PERFIL_ALTERAR));

        for (Pagina pagina : Pagina.values()) {
            autorizacao.requestMatchers(pagina.getCaminho()).access(regraDe(pagina));
        }

        autorizacao.anyRequest().denyAll();
    }

    public static AuthorizationManager<RequestAuthorizationContext> regraDe(Pagina pagina) {
        return (autenticacao, contexto) -> new AuthorizationDecision(pagina.permite(autenticacao.get()));
    }

    private static AuthorizationManager<RequestAuthorizationContext> exige(CodigoPermissao codigo) {
        return (autenticacao, contexto) -> new AuthorizationDecision(possui(autenticacao.get(), codigo));
    }

    private static boolean possui(Authentication autenticacao, CodigoPermissao codigo) {
        return Pagina.administrador(autenticacao) || (Pagina.autenticado(autenticacao)
                && autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> codigo.getAutoridade().equals(autoridade.getAuthority())));
    }
}
