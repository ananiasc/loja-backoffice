package br.com.ananias.lojabackoffice.security.login;

@FunctionalInterface
public interface VerificadorDeSenha {

    boolean confere(String senha, String hash);
}
