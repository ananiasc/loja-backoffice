package br.com.ananias.lojabackoffice.dto;

public class ReservaDeLogin {

    private final OrigemDoLogin origem;
    private ReservaDeTentativa doIp;
    private ReservaDeTentativa doLogin;

    public ReservaDeLogin(OrigemDoLogin origem) {
        this.origem = origem;
    }

    public OrigemDoLogin getOrigem() {
        return origem;
    }

    public ReservaDeTentativa getDoIp() {
        return doIp;
    }

    public void setDoIp(ReservaDeTentativa doIp) {
        this.doIp = doIp;
    }

    public ReservaDeTentativa getDoLogin() {
        return doLogin;
    }

    public void setDoLogin(ReservaDeTentativa doLogin) {
        this.doLogin = doLogin;
    }

    public boolean bloqueadaPeloIp() {
        return doIp == null;
    }

    public boolean bloqueadaPeloLogin() {
        return doIp != null && doLogin == null;
    }
}
