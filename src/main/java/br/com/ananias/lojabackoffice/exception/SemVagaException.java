package br.com.ananias.lojabackoffice.exception;

public class SemVagaException extends RuntimeException {

    public SemVagaException() {
        super("Sem vaga para conferir a senha");
    }
}
