package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.dto.OrigemDoLogin;
import br.com.ananias.lojabackoffice.dto.ReservaDeLogin;
import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.service.LimiteDeTentativasService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AutenticadorLoginTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private ConferenciaSenha conferencia;

    @Mock
    private VagaDeConferencia vaga;

    @Mock
    private LimiteDeTentativasService limites;

    private AutenticadorLogin autenticador;
    private ReservaDeLogin reserva;

    @BeforeEach
    void montar() {
        autenticador = new AutenticadorLogin(usuarios, conferencia, limites);
        reserva = new ReservaDeLogin(new OrigemDoLogin("ana", ""));
        reserva.setDoIp(mock(ReservaDeTentativa.class));
        reserva.setDoLogin(mock(ReservaDeTentativa.class));
        when(limites.reservarLogin(anyString(), anyString())).thenReturn(reserva);
        when(conferencia.reservar()).thenReturn(vaga);
    }

    @Test
    void caracteresDeControleViramSublinhadoNoLog() {
        assertThat(AutenticadorLogin.paraLog("adm\nin\u0000\r")).isEqualTo("adm_in__");
        assertThat(AutenticadorLogin.paraLog("x".repeat(200))).hasSize(81);
    }

    @Test
    void bloqueioPeloIpOuPeloUsuarioRecusaSemConferirASenha() {
        reserva.setDoLogin(null);
        assertThatThrownBy(() -> autenticador.authenticate(pedido()))
                .isInstanceOf(BadCredentialsException.class).hasMessage(SegurancaConst.MENSAGEM_FALHA);

        reserva.setDoIp(null);
        assertThatThrownBy(() -> autenticador.authenticate(pedido()))
                .isInstanceOf(BadCredentialsException.class).hasMessage(SegurancaConst.MENSAGEM_FALHA);

        verify(conferencia, never()).reservar();
        verify(limites, never()).devolverLogin(any());
        verify(limites, never()).limparLogin(any());
    }

    @Test
    void senhaErradaFicaContadaEServicoOcupadoDevolve() {
        assertThatThrownBy(() -> autenticador.authenticate(pedido()))
                .isInstanceOf(BadCredentialsException.class);
        verify(limites, never()).devolverLogin(any());
        verify(limites, never()).limparLogin(any());

        when(conferencia.reservar()).thenThrow(new AuthenticationServiceException("ocupado"));
        assertThatThrownBy(() -> autenticador.authenticate(pedido()))
                .isInstanceOf(AuthenticationServiceException.class);
        verify(limites).devolverLogin(reserva);
        verify(limites, never()).limparLogin(any());
    }

    private static UsernamePasswordAuthenticationToken pedido() {
        return UsernamePasswordAuthenticationToken.unauthenticated("ana", "Senha1234");
    }
}
