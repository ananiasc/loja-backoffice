package br.com.ananias.lojabackoffice.security.login;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

public class TentativasDaChave {

    private final Object trava;
    private final Deque<ReservaDeTentativa> reservas = new ArrayDeque<>();
    private Instant ultimoAcesso;

    public TentativasDaChave(Object trava) {
        this.trava = trava;
    }

    Instant getUltimoAcesso() {
        return ultimoAcesso;
    }

    void acessarEm(Instant momento) {
        ultimoAcesso = momento;
    }

    int quantidade() {
        return reservas.size();
    }

    Instant primeira() {
        return reservas.getFirst().getMomento();
    }

    void adicionar(ReservaDeTentativa reserva) {
        reservas.addLast(reserva);
    }

    void descartarAte(Instant inicioDaJanela) {
        while (!reservas.isEmpty() && !reservas.getFirst().getMomento().isAfter(inicioDaJanela)) {
            reservas.removeFirst();
        }
    }

    void devolver(ReservaDeTentativa reserva) {
        synchronized (trava) {
            reservas.remove(reserva);
        }
    }
}
