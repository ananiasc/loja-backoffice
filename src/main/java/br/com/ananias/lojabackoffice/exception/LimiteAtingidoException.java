package br.com.ananias.lojabackoffice.exception;

import java.time.Duration;

public class LimiteAtingidoException extends RuntimeException {

    private final Duration espera;

    public LimiteAtingidoException(Duration espera) {
        super("Limite de tentativas atingido");
        this.espera = espera;
    }

    public Duration getEspera() {
        return espera;
    }
}
