package br.com.ananias.lojabackoffice.dto;

import java.time.Instant;

public final class ReservaDeTentativa {

    private final Object chave;
    private final Instant momento;

    public ReservaDeTentativa(Object chave, Instant momento) {
        this.chave = chave;
        this.momento = momento;
    }

    public Object getChave() {
        return chave;
    }

    public Instant getMomento() {
        return momento;
    }
}
