package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.util.Textos;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import static org.assertj.core.api.Assertions.assertThat;

class RegraDeSenhaETextosTest {

    @Test
    void regraDeSenha() {
        assertThat(RegraDeSenha.atende("Senha123")).isTrue();
        assertThat(RegraDeSenha.atende("Senha12")).isFalse();
        assertThat(RegraDeSenha.atende("somenteletras")).isFalse();
        assertThat(RegraDeSenha.atende("12345678")).isFalse();
        assertThat(RegraDeSenha.atende("Senha123\u0000")).isFalse();
        assertThat(RegraDeSenha.atende("a1" + "é".repeat(36))).isFalse();
        assertThat(RegraDeSenha.atende(null)).isFalse();
    }

    @Test
    void caracteresDeControleViramSublinhadoNoLog() {
        assertThat(Textos.paraLog("adm\nin\u0000\r")).isEqualTo("adm_in__");
        assertThat(Textos.paraLog("x".repeat(200))).hasSize(81);
    }

    @Test
    void loginAceitaSoOFormatoCombinado() {
        assertThat(Textos.loginValido(Textos.normalizarLogin(" Maria.Silva@loja "))).isTrue();
        assertThat(Textos.loginValido("ab")).isFalse();
        assertThat(Textos.loginValido("maria silva")).isFalse();
        assertThat(Textos.loginValido("joão")).isFalse();
        assertThat(Textos.loginValido("a".repeat(61))).isFalse();
    }

    @Test
    void administradorPassaEmTodaPaginaEDemaisSoComAPermissao() {
        Authentication administrador = autenticado(SegurancaConst.AUTORIDADE_ADMINISTRADOR);
        Authentication vendedor = autenticado(CodigoPermissao.PRODUTO_VISUALIZAR.getAutoridade());
        Authentication anonimo = new AnonymousAuthenticationToken("chave", "anonimo",
                AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

        for (Pagina pagina : Pagina.values()) {
            assertThat(pagina.permite(administrador)).as(pagina.name()).isTrue();
            assertThat(pagina.permite(anonimo)).as(pagina.name()).isFalse();
            assertThat(pagina.permite(null)).as(pagina.name()).isFalse();
        }
        assertThat(Pagina.PRODUTOS.permite(vendedor)).isTrue();
        assertThat(Pagina.ALTERAR_SENHA.permite(vendedor)).isTrue();
        assertThat(Pagina.USUARIOS.permite(vendedor)).isFalse();
        assertThat(Pagina.MONITORAMENTO.permite(vendedor)).isFalse();
        assertThat(Pagina.entradaDe(vendedor)).isEqualTo(Pagina.PRODUTOS);
        assertThat(Pagina.entradaDe(autenticado())).isEqualTo(Pagina.ALTERAR_SENHA);
        assertThat(Pagina.entradaDe(administrador)).isEqualTo(Pagina.INICIO);
    }

    private static Authentication autenticado(String... autoridades) {
        return UsernamePasswordAuthenticationToken.authenticated("u", null, AuthorityUtils.createAuthorityList(autoridades));
    }
}
