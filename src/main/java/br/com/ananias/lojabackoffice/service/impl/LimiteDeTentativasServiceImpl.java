package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.OrigemDoLogin;
import br.com.ananias.lojabackoffice.dto.RegraDeTentativas;
import br.com.ananias.lojabackoffice.dto.ReservaDeLogin;
import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;
import br.com.ananias.lojabackoffice.service.LimiteDeTentativasService;
import br.com.ananias.lojabackoffice.service.impl.tentativa.JanelaDeTentativas;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

@Service
public class LimiteDeTentativasServiceImpl implements LimiteDeTentativasService {

    static final int FALHAS_POR_LOGIN_E_IP = 5;
    static final int FALHAS_POR_IP = 30;
    static final Duration JANELA_DE_FALHAS = Duration.ofMinutes(15);
    static final int FALHAS_NA_TROCA_DE_SENHA = 5;
    static final Duration BLOQUEIO_DA_TROCA_DE_SENHA = Duration.ofMinutes(15);
    static final int MAXIMO_DE_ENTRADAS = 10_000;

    private final JanelaDeTentativas<String> falhasPorIp;
    private final JanelaDeTentativas<OrigemDoLogin> falhasPorLogin;
    private final JanelaDeTentativas<Long> falhasNaTrocaDeSenha;

    public LimiteDeTentativasServiceImpl(Clock relogio) {
        this.falhasPorIp = new JanelaDeTentativas<>(regra(FALHAS_POR_IP, JANELA_DE_FALHAS), relogio);
        this.falhasPorLogin = new JanelaDeTentativas<>(regra(FALHAS_POR_LOGIN_E_IP, JANELA_DE_FALHAS), relogio);
        this.falhasNaTrocaDeSenha = new JanelaDeTentativas<>(
                regra(FALHAS_NA_TROCA_DE_SENHA, BLOQUEIO_DA_TROCA_DE_SENHA), relogio);
    }

    @Override
    public ReservaDeLogin reservarLogin(String login, String ip) {
        ReservaDeLogin reserva = new ReservaDeLogin(new OrigemDoLogin(login, ip));
        Optional<ReservaDeTentativa> doIp = falhasPorIp.reservar(ip);
        if (doIp.isEmpty()) {
            return reserva;
        }
        reserva.setDoIp(doIp.get());
        Optional<ReservaDeTentativa> doLogin = falhasPorLogin.reservar(reserva.getOrigem());
        if (doLogin.isEmpty()) {
            falhasPorIp.devolver(reserva.getDoIp());
            return reserva;
        }
        reserva.setDoLogin(doLogin.get());
        return reserva;
    }

    @Override
    public void devolverLogin(ReservaDeLogin reserva) {
        falhasPorLogin.devolver(reserva.getDoLogin());
        falhasPorIp.devolver(reserva.getDoIp());
    }

    @Override
    public void limparLogin(ReservaDeLogin reserva) {
        falhasPorLogin.limpar(reserva.getOrigem());
        falhasPorIp.devolver(reserva.getDoIp());
    }

    @Override
    public Optional<ReservaDeTentativa> reservarTrocaDeSenha(Long usuarioId) {
        return falhasNaTrocaDeSenha.reservar(usuarioId);
    }

    @Override
    public void devolverTrocaDeSenha(ReservaDeTentativa reserva) {
        falhasNaTrocaDeSenha.devolver(reserva);
    }

    @Override
    public void limparTrocaDeSenha(Long usuarioId) {
        falhasNaTrocaDeSenha.limpar(usuarioId);
    }

    int quantidadeDeEntradasDoIp() {
        return falhasPorIp.quantidadeDeEntradas();
    }

    private static RegraDeTentativas regra(int limite, Duration janela) {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(limite);
        regra.setJanela(janela);
        regra.setMaximoDeEntradas(MAXIMO_DE_ENTRADAS);
        return regra;
    }
}
