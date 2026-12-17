package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;
import br.com.ananias.lojabackoffice.dto.TrocaDeSenhaForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.login.ConferenciaSenha;
import br.com.ananias.lojabackoffice.service.LimiteDeTentativasService;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.support.EntidadesEmMemoria;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.SENHA;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MinhaSenhaServiceImplTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private ConferenciaSenha conferencia;

    @Mock
    private PasswordEncoder codificador;

    @Mock
    private UsuarioLogadoService sessoes;

    @Mock
    private LimiteDeTentativasService limites;

    @Mock
    private ReservaDeTentativa reserva;

    private MinhaSenhaServiceImpl servico;
    private Usuario usuario;

    @BeforeEach
    void montar() {
        servico = new MinhaSenhaServiceImpl(usuarios, conferencia, codificador, new Acesso(), sessoes, limites);
        when(limites.reservarTrocaDeSenha(anyLong())).thenReturn(Optional.of(reserva));
        when(codificador.encode(any())).thenAnswer(chamada -> "hash:" + chamada.getArgument(0));
        when(conferencia.confere(anyString(), anyString())).thenAnswer(chamada ->
                chamada.getArgument(1).equals("hash:" + chamada.getArgument(0)));
        usuario = usuario(perfil(CodigoPermissao.INICIO_VISUALIZAR));
        usuario.trocarSenha("hash:" + SENHA);
        when(usuarios.findById(usuario.getId())).thenReturn(Optional.of(usuario));
        comoUsuario(usuario);
    }

    @AfterEach
    void sair() {
        EntidadesEmMemoria.sair();
    }

    @Test
    void trocaExigeASenhaAtualARegraENaoRepete() {
        assertThatThrownBy(() -> servico.alterar(troca("Errada123", "NovaSenha1")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("atual não confere");
        assertThatThrownBy(() -> servico.alterar(troca(SENHA, "fraca")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("8 caracteres");
        assertThatThrownBy(() -> servico.alterar(comConfirmacao(troca(SENHA, "NovaSenha1"), "Diferente1")))
                .isInstanceOf(NegocioException.class).hasMessageContaining("confirmação");
        assertThatThrownBy(() -> servico.alterar(troca(SENHA, SENHA)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("diferente da atual");
        assertThat(usuario.getSenha()).isEqualTo("hash:" + SENHA);
        verify(sessoes, never()).encerrarDoUsuarioAoConfirmar(anyLong());

        servico.alterar(troca(SENHA, "NovaSenha1"));

        assertThat(usuario.getSenha()).isEqualTo("hash:NovaSenha1");
        verify(usuarios).flush();
        verify(sessoes).encerrarDoUsuarioAoConfirmar(usuario.getId());
        verify(limites, times(4)).limparTrocaDeSenha(usuario.getId());
        verify(limites, never()).devolverTrocaDeSenha(any());
    }

    @Test
    void erroDaSenhaAtualFicaContado() {
        assertThatThrownBy(() -> servico.alterar(troca("Errada123", "NovaSenha1")))
                .hasMessageContaining("atual não confere");

        verify(limites).reservarTrocaDeSenha(usuario.getId());
        verify(limites, never()).devolverTrocaDeSenha(any());
        verify(limites, never()).limparTrocaDeSenha(anyLong());
    }

    @Test
    void bloqueadaNaoConfereASenha() {
        when(limites.reservarTrocaDeSenha(usuario.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.alterar(troca(SENHA, "NovaSenha1")))
                .isInstanceOf(NegocioException.class).hasMessage(SegurancaConst.MENSAGEM_TROCA_BLOQUEADA);
        assertThat(usuario.getSenha()).isEqualTo("hash:" + SENHA);
        verify(usuarios, never()).findById(any());
        verify(conferencia, never()).confere(anyString(), anyString());
    }

    @Test
    void servicoOcupadoNaoContaComoErro() {
        when(conferencia.confere(anyString(), anyString())).thenThrow(new AuthenticationServiceException("ocupado"));
        assertThatThrownBy(() -> servico.alterar(troca(SENHA, "NovaSenha1")))
                .isInstanceOf(NegocioException.class).hasMessage(SegurancaConst.MENSAGEM_OCUPADO);
        verify(limites).devolverTrocaDeSenha(reserva);
        verify(limites, never()).limparTrocaDeSenha(anyLong());
        doAnswer(chamada -> chamada.getArgument(1).equals("hash:" + chamada.getArgument(0)))
                .when(conferencia).confere(anyString(), anyString());

        servico.alterar(troca(SENHA, "NovaSenha1"));

        assertThat(usuario.getSenha()).isEqualTo("hash:NovaSenha1");
    }

    private static TrocaDeSenhaForm troca(String atual, String nova) {
        TrocaDeSenhaForm troca = new TrocaDeSenhaForm();
        troca.setAtual(atual);
        troca.setNova(nova);
        troca.setConfirmacao(nova);
        return troca;
    }

    private static TrocaDeSenhaForm comConfirmacao(TrocaDeSenhaForm troca, String confirmacao) {
        troca.setConfirmacao(confirmacao);
        return troca;
    }
}
