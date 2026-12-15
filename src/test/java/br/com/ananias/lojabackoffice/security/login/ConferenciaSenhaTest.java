package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.security.SegurancaConst;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Semaphore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConferenciaSenhaTest {

    @Test
    void hashFicticioTemOMesmoCustoDoReal() {
        assertThat(ConferenciaSenha.hashFicticio()).startsWith("$2a$" + SegurancaConst.CUSTO_BCRYPT + "$");
    }

    @Test
    void semUsuarioFazOMesmoTrabalhoDeUmaConferenciaReal() {
        List<String> hashes = Collections.synchronizedList(new ArrayList<>());
        ConferenciaSenha conferencia = new ConferenciaSenha(new Semaphore(1), (senha, hash) -> {
            hashes.add(hash);
            return false;
        });

        try (VagaDeConferencia vaga = conferencia.reservar()) {
            assertThat(vaga.confereSemUsuario("qualquer")).isFalse();
        }

        assertThat(hashes).containsExactly(ConferenciaSenha.hashFicticio());
    }

    @Test
    void hashDeCustoMenorCompletaOTrabalhoAteOCustoPadrao() {
        List<String> hashes = Collections.synchronizedList(new ArrayList<>());
        ConferenciaSenha conferencia = new ConferenciaSenha(new Semaphore(1), (senha, hash) -> {
            hashes.add(hash);
            return BCrypt.checkpw(senha, hash);
        });
        String hash = BCrypt.hashpw("Senha12345", BCrypt.gensalt(10));

        assertThat(conferencia.confere("Senha12345", hash)).isTrue();
        assertThat(hashes).hasSize(1 + SegurancaConst.CUSTO_BCRYPT - 10);
    }

    @Test
    void senhaNulaOuHashInvalidoNaoConferem() {
        ConferenciaSenha conferencia = new ConferenciaSenha();
        String hash = BCrypt.hashpw("Senha12345", BCrypt.gensalt(4));

        assertThat(conferencia.confere(null, hash)).isFalse();
        assertThat(conferencia.confere("Senha12345", "nao-e-hash")).isFalse();
        assertThat(conferencia.confere("Senha12345", hash)).isTrue();
    }

    @Test
    void semVagaDesisteEmAte800Milissegundos() {
        ConferenciaSenha conferencia = new ConferenciaSenha(new Semaphore(0));
        long inicio = System.nanoTime();

        assertThatThrownBy(conferencia::reservar).isInstanceOf(AuthenticationServiceException.class);

        long decorrido = (System.nanoTime() - inicio) / 1_000_000;
        assertThat(decorrido).isBetween(700L, 2_000L);
    }

    @Test
    void vagaEDevolvidaAoFechar() {
        Semaphore vagas = new Semaphore(1);
        ConferenciaSenha conferencia = new ConferenciaSenha(vagas, (senha, hash) -> true);

        conferencia.reservar().close();
        conferencia.confere("x", ConferenciaSenha.hashFicticio());

        assertThat(vagas.availablePermits()).isEqualTo(1);
    }
}
