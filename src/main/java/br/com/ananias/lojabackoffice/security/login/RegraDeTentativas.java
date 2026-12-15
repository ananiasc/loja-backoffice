package br.com.ananias.lojabackoffice.security.login;

import lombok.Data;

import java.time.Duration;

@Data
public class RegraDeTentativas {

    private int limite;
    private Duration janela;
    private int maximoDeEntradas;
}
