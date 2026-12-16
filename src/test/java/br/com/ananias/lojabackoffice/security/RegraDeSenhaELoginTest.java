package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.model.Usuario;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RegraDeSenhaELoginTest {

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
    void loginAceitaSoOFormatoCombinado() {
        assertThat(Usuario.loginValido(Usuario.normalizarLogin(" Maria.Silva@loja "))).isTrue();
        assertThat(Usuario.loginValido("ab")).isFalse();
        assertThat(Usuario.loginValido("maria silva")).isFalse();
        assertThat(Usuario.loginValido("joão")).isFalse();
        assertThat(Usuario.loginValido("a".repeat(61))).isFalse();
    }
}
