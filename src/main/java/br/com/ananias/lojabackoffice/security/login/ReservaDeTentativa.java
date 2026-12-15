package br.com.ananias.lojabackoffice.security.login;

import java.time.Instant;

public class ReservaDeTentativa {

    private final TentativasDaChave origem;
    private final Instant momento;

    ReservaDeTentativa(TentativasDaChave origem, Instant momento) {
        this.origem = origem;
        this.momento = momento;
    }

    Instant getMomento() {
        return momento;
    }

    public void devolver() {
        origem.devolver(this);
    }
}
