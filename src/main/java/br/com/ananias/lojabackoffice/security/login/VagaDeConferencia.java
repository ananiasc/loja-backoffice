package br.com.ananias.lojabackoffice.security.login;

public class VagaDeConferencia implements AutoCloseable {

    private final ConferenciaSenha conferencia;
    private boolean liberada;

    VagaDeConferencia(ConferenciaSenha conferencia) {
        this.conferencia = conferencia;
    }

    public boolean confere(String senha, String hash) {
        return conferencia.conferirIgualandoOTrabalho(senha, hash);
    }

    public boolean confereSemUsuario(String senha) {
        conferencia.conferirIgualandoOTrabalho(senha, null);
        return false;
    }

    @Override
    public void close() {
        if (!liberada) {
            liberada = true;
            conferencia.liberarVaga();
        }
    }
}
