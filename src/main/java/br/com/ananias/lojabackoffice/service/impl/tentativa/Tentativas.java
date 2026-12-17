package br.com.ananias.lojabackoffice.service.impl.tentativa;

import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

final class Tentativas {

    private final Deque<ReservaDeTentativa> reservas = new ArrayDeque<>();
    private Instant ultimoAcesso;

    void registrarAcesso(Instant agora) {
        ultimoAcesso = agora;
    }

    Instant getUltimoAcesso() {
        return ultimoAcesso;
    }

    void descartarAte(Instant inicioDaJanela) {
        while (!reservas.isEmpty() && !reservas.getFirst().getMomento().isAfter(inicioDaJanela)) {
            reservas.removeFirst();
        }
    }

    int quantidade() {
        return reservas.size();
    }

    void adicionar(ReservaDeTentativa reserva) {
        reservas.addLast(reserva);
    }

    void remover(ReservaDeTentativa reserva) {
        reservas.remove(reserva);
    }
}
