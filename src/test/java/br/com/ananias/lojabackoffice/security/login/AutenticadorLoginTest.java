package br.com.ananias.lojabackoffice.security.login;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AutenticadorLoginTest {

    @Test
    void caracteresDeControleViramSublinhadoNoLog() {
        assertThat(AutenticadorLogin.paraLog("adm\nin\u0000\r")).isEqualTo("adm_in__");
        assertThat(AutenticadorLogin.paraLog("x".repeat(200))).hasSize(81);
    }
}
