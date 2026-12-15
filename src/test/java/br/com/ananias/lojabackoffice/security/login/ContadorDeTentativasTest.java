package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.exception.LimiteAtingidoException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
        ContadorDeTentativas<String> contador = new ContadorDeTentativas<>(3, Duration.ofMinutes(15), 100, relogio);
        for (int tentativa = 0; tentativa < 3; tentativa++) {
            contador.reservar("a");
        }

        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(LimiteAtingidoException.class);
        assertThat(contador.bloqueado("a")).isTrue();
        contador.reservar("b");

        agora.set(agora.get().plus(Duration.ofMinutes(15)).plusSeconds(1));
        contador.reservar("a");
        assertThat(contador.bloqueado("a")).isFalse();
    }

    @Test
    void reservaDevolvidaNaoConta() {
        ContadorDeTentativas<String> contador = new ContadorDeTentativas<>(1, Duration.ofMinutes(15), 100, relogio);

        contador.reservar("a").devolver();
        contador.reservar("a");

        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(LimiteAtingidoException.class);
        contador.limpar("a");
        contador.reservar("a");
    }

    @Test
    void limitaAQuantidadeDeChavesEmMemoria() {
        ContadorDeTentativas<Integer> contador = new ContadorDeTentativas<>(5, Duration.ofMinutes(15), 10, relogio);
        for (int chave = 0; chave < 50; chave++) {
            contador.reservar(chave);
        }

        assertThat(contador.quantidadeDeEntradas()).isEqualTo(10);
    }
}
