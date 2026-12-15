package br.com.ananias.lojabackoffice.security.login;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class ContadorDeTentativasTest {

    private final AtomicReference<Instant> agora = new AtomicReference<>(Instant.parse("2026-01-01T10:00:00Z"));
    private final Clock relogio = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora.get();
        }
    };

    @Test
    void bloqueiaNoLimiteEDesbloqueiaQuandoAJanelaPassa() {
        ContadorDeTentativas<String> contador = new ContadorDeTentativas<>(regra(3, 100), relogio);
        for (int tentativa = 0; tentativa < 3; tentativa++) {
            contador.reservar("a");
        }

        assertThat(contador.reservar("a")).isEmpty();
        assertThat(contador.bloqueado("a")).isTrue();
        contador.reservar("b");

        agora.set(agora.get().plus(Duration.ofMinutes(15)).plusSeconds(1));
        contador.reservar("a");
        assertThat(contador.bloqueado("a")).isFalse();
    }

    @Test
    void reservaDevolvidaNaoConta() {
        ContadorDeTentativas<String> contador = new ContadorDeTentativas<>(regra(1, 100), relogio);

        contador.reservar("a").orElseThrow().devolver();
        contador.reservar("a");

        assertThat(contador.reservar("a")).isEmpty();
        contador.limpar("a");
        contador.reservar("a");
    }

    @Test
    void limitaAQuantidadeDeChavesEmMemoria() {
        ContadorDeTentativas<Integer> contador = new ContadorDeTentativas<>(regra(5, 10), relogio);
        for (int chave = 0; chave < 50; chave++) {
            contador.reservar(chave);
        }

        assertThat(contador.quantidadeDeEntradas()).isEqualTo(10);
    }

    private static RegraDeTentativas regra(int limite, int maximoDeEntradas) {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(limite);
        regra.setJanela(Duration.ofMinutes(15));
        regra.setMaximoDeEntradas(maximoDeEntradas);
        return regra;
    }
}
