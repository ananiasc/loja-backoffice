package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ReservaDeLogin;
import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;

import java.util.Optional;

public interface LimiteDeTentativasService {

    ReservaDeLogin reservarLogin(String login, String ip);

    void devolverLogin(ReservaDeLogin reserva);

    void limparLogin(ReservaDeLogin reserva);

    Optional<ReservaDeTentativa> reservarTrocaDeSenha(Long usuarioId);

    void devolverTrocaDeSenha(ReservaDeTentativa reserva);

    void limparTrocaDeSenha(Long usuarioId);
}
