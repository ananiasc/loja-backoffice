package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ReservaDeLogin;
import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class LimiteDeTentativasServiceImplTest {

    private static final String IP = "10.0.0.1";

    private final AtomicReference<Instant> agora = new AtomicReference<>(Instant.parse("2026-01-01T10:00:00Z"));
    private final Clock relogio = new Clock() {
        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora.get();
        }
    };
    private final LimiteDeTentativasServiceImpl limites = new LimiteDeTentativasServiceImpl(relogio);

    @Test
    void bloqueiaOLoginNoLimiteDoUsuarioEDesbloqueiaQuandoAJanelaPassa() {
        for (int tentativa = 0; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            assertThat(limites.reservarLogin("ana", IP).bloqueadaPeloLogin()).isFalse();
        }

        ReservaDeLogin bloqueada = limites.reservarLogin("ana", IP);
        assertThat(bloqueada.bloqueadaPeloIp()).isFalse();
        assertThat(bloqueada.bloqueadaPeloLogin()).isTrue();
        assertThat(limites.reservarLogin("bia", IP).bloqueadaPeloLogin()).isFalse();
        assertThat(limites.reservarLogin("ana", "10.0.0.2").bloqueadaPeloLogin()).isFalse();

        agora.set(agora.get().plus(LimiteDeTentativasServiceImpl.JANELA_DE_FALHAS).plusSeconds(1));
        assertThat(limites.reservarLogin("ana", IP).bloqueadaPeloLogin()).isFalse();
    }

    @Test
    void bloqueiaPeloIpComLoginsDiferentesSemContarOBloqueioDoUsuario() {
        for (int tentativa = 0; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_IP; tentativa++) {
            assertThat(limites.reservarLogin("u" + tentativa, IP).bloqueadaPeloIp()).isFalse();
        }

        ReservaDeLogin bloqueada = limites.reservarLogin("outro", IP);
        assertThat(bloqueada.bloqueadaPeloIp()).isTrue();
        assertThat(bloqueada.bloqueadaPeloLogin()).isFalse();
    }

    @Test
    void reservaDoIpVoltaQuandoOUsuarioEstaBloqueado() {
        for (int tentativa = 0; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            limites.reservarLogin("ana", IP);
        }
        for (int tentativa = 0; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_IP; tentativa++) {
            assertThat(limites.reservarLogin("ana", IP).bloqueadaPeloLogin()).isTrue();
        }

        int restantes = LimiteDeTentativasServiceImpl.FALHAS_POR_IP - LimiteDeTentativasServiceImpl.FALHAS_POR_LOGIN_E_IP;
        for (int tentativa = 0; tentativa < restantes; tentativa++) {
            assertThat(limites.reservarLogin("u" + tentativa, IP).bloqueadaPeloIp()).isFalse();
        }
        assertThat(limites.reservarLogin("mais", IP).bloqueadaPeloIp()).isTrue();
    }

    @Test
    void loginDevolvidoOuLimpoNaoConta() {
        for (int tentativa = 0; tentativa < 10; tentativa++) {
            limites.devolverLogin(limites.reservarLogin("ana", IP));
        }
        for (int tentativa = 1; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            limites.reservarLogin("ana", IP);
        }
        limites.limparLogin(limites.reservarLogin("ana", IP));

        for (int tentativa = 0; tentativa < LimiteDeTentativasServiceImpl.FALHAS_POR_LOGIN_E_IP; tentativa++) {
            assertThat(limites.reservarLogin("ana", IP).bloqueadaPeloLogin()).isFalse();
        }
        assertThat(limites.reservarLogin("ana", IP).bloqueadaPeloLogin()).isTrue();
    }

    @Test
    void trocaDeSenhaBloqueiaNoLimiteEVoltaComDevolucaoLimpezaOuJanela() {
        for (int erro = 0; erro < LimiteDeTentativasServiceImpl.FALHAS_NA_TROCA_DE_SENHA; erro++) {
            assertThat(limites.reservarTrocaDeSenha(1L)).isPresent();
        }
        assertThat(limites.reservarTrocaDeSenha(1L)).isEmpty();
        assertThat(limites.reservarTrocaDeSenha(2L)).isPresent();

        limites.limparTrocaDeSenha(1L);
        ReservaDeTentativa reserva = limites.reservarTrocaDeSenha(1L).orElseThrow();
        limites.devolverTrocaDeSenha(reserva);
        for (int erro = 0; erro < LimiteDeTentativasServiceImpl.FALHAS_NA_TROCA_DE_SENHA; erro++) {
            assertThat(limites.reservarTrocaDeSenha(1L)).isPresent();
        }
        assertThat(limites.reservarTrocaDeSenha(1L)).isEmpty();

        agora.set(agora.get().plus(LimiteDeTentativasServiceImpl.BLOQUEIO_DA_TROCA_DE_SENHA).plusSeconds(1));
        assertThat(limites.reservarTrocaDeSenha(1L)).isPresent();
    }

    @Test
    void limitaAQuantidadeDeChavesEmMemoria() {
        for (int chave = 0; chave < LimiteDeTentativasServiceImpl.MAXIMO_DE_ENTRADAS + 50; chave++) {
            limites.devolverLogin(limites.reservarLogin("ana", "ip-" + chave));
        }

        assertThat(limites.quantidadeDeEntradasDoIp()).isEqualTo(LimiteDeTentativasServiceImpl.MAXIMO_DE_ENTRADAS);
    }
}
