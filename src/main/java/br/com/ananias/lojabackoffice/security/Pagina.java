package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public enum Pagina {

    RAIZ("/", TipoAcesso.AUTENTICADO),
    INICIO("/app/inicio.xhtml", CodigoPermissao.INICIO_VISUALIZAR),
    PRODUTOS("/app/produtos.xhtml", CodigoPermissao.PRODUTO_VISUALIZAR),
    USUARIOS("/app/usuario/listar.xhtml", CodigoPermissao.USUARIO_VISUALIZAR),
    VISUALIZAR_USUARIO("/app/usuario/visualizar.xhtml", CodigoPermissao.USUARIO_VISUALIZAR),
    CADASTRO_USUARIO("/app/usuario/cadastro.xhtml", CodigoPermissao.USUARIO_INCLUIR, CodigoPermissao.USUARIO_ALTERAR),
    PERFIS("/app/perfil/listar.xhtml", CodigoPermissao.PERFIL_VISUALIZAR),
    VISUALIZAR_PERFIL("/app/perfil/visualizar.xhtml", CodigoPermissao.PERFIL_VISUALIZAR),
    CADASTRO_PERFIL("/app/perfil/cadastro.xhtml", CodigoPermissao.PERFIL_INCLUIR, CodigoPermissao.PERFIL_ALTERAR),
    SESSOES("/app/administracao/sessoes.xhtml", CodigoPermissao.SESSAO_VISUALIZAR),
    APARENCIA("/app/aparencia.xhtml", CodigoPermissao.APARENCIA_ALTERAR),
    ALTERAR_SENHA("/app/senha.xhtml", TipoAcesso.AUTENTICADO),
    MONITORAMENTO("/actuator/**", CodigoPermissao.MONITORAMENTO_VISUALIZAR);

    public static final List<Pagina> ORDEM_DE_ENTRADA =
            List.of(INICIO, PRODUTOS, USUARIOS, PERFIS, SESSOES, APARENCIA, ALTERAR_SENHA);

    private final String caminho;
    private final TipoAcesso tipoAcesso;
    private final Set<String> autoridades;

    Pagina(String caminho, TipoAcesso tipoAcesso) {
        this.caminho = caminho;
        this.tipoAcesso = tipoAcesso;
        this.autoridades = Set.of();
    }

    Pagina(String caminho, CodigoPermissao... permissoes) {
        this.caminho = caminho;
        this.tipoAcesso = TipoAcesso.PERMISSOES;
        this.autoridades = Set.of(permissoes).stream()
                .map(CodigoPermissao::getAutoridade)
                .collect(Collectors.toUnmodifiableSet());
    }

    public String getCaminho() {
        return caminho;
    }

    public TipoAcesso getTipoAcesso() {
        return tipoAcesso;
    }

    public boolean permite(Authentication autenticacao) {
        if (!autenticado(autenticacao)) {
            return false;
        }
        if (administrador(autenticacao)) {
            return true;
        }
        return switch (tipoAcesso) {
            case AUTENTICADO -> true;
            case ADMINISTRADOR -> false;
            case PERMISSOES -> autenticacao.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .anyMatch(autoridades::contains);
        };
    }

    public static boolean autenticado(Authentication autenticacao) {
        return autenticacao != null && autenticacao.isAuthenticated()
                && !(autenticacao instanceof AnonymousAuthenticationToken);
    }

    public static boolean administrador(Authentication autenticacao) {
        return autenticado(autenticacao) && autenticacao.getAuthorities().stream()
                .anyMatch(autoridade -> SegurancaConst.AUTORIDADE_ADMINISTRADOR.equals(autoridade.getAuthority()));
    }

    public static Pagina entradaDe(Authentication autenticacao) {
        return ORDEM_DE_ENTRADA.stream().filter(pagina -> pagina.permite(autenticacao)).findFirst()
                .orElse(ALTERAR_SENHA);
    }
}
