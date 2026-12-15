package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.support.Cenario;
import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TesteDeIntegracao
class MinhaSenhaServiceTest {

    @Autowired
    private MinhaSenhaService servico;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private Cenario cenario;

    @Autowired
    private SessionRegistry registro;

    @Autowired
    private PasswordEncoder codificador;

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void trocaExigeASenhaAtualARegraENaoRepete() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        UsuarioLogado logado = cenario.comoUsuario(usuario);
        String outraSessao = UUID.randomUUID().toString();
        registro.registerNewSession(outraSessao, logado);

        assertThatThrownBy(() -> servico.alterar("Errada123", "NovaSenha1", "NovaSenha1"))
                .isInstanceOf(NegocioException.class).hasMessageContaining("atual não confere");
        assertThatThrownBy(() -> servico.alterar(Cenario.SENHA, "fraca", "fraca"))
                .isInstanceOf(NegocioException.class).hasMessageContaining("8 caracteres");
        assertThatThrownBy(() -> servico.alterar(Cenario.SENHA, "NovaSenha1", "Diferente1"))
                .isInstanceOf(NegocioException.class).hasMessageContaining("confirmação");
        assertThatThrownBy(() -> servico.alterar(Cenario.SENHA, Cenario.SENHA, Cenario.SENHA))
                .isInstanceOf(NegocioException.class).hasMessageContaining("diferente da atual");

        servico.alterar(Cenario.SENHA, "NovaSenha1", "NovaSenha1");

        assertThat(codificador.matches("NovaSenha1", usuarios.findById(usuario.getId()).orElseThrow().getSenha())).isTrue();
        assertThat(registro.getSessionInformation(outraSessao).isExpired()).isTrue();
    }

    @Test
    void bloqueiaAposCincoErrosDaSenhaAtual() {
        Usuario usuario = cenario.usuario(cenario.perfil(CodigoPermissao.INICIO_VISUALIZAR));
        cenario.comoUsuario(usuario);
        for (int erro = 0; erro < SegurancaConst.FALHAS_NA_TROCA_DE_SENHA; erro++) {
            assertThatThrownBy(() -> servico.alterar("Errada123", "NovaSenha1", "NovaSenha1"))
                    .hasMessageContaining("atual não confere");
        }

        assertThatThrownBy(() -> servico.alterar(Cenario.SENHA, "NovaSenha1", "NovaSenha1"))
                .isInstanceOf(NegocioException.class).hasMessage(SegurancaConst.MENSAGEM_TROCA_BLOQUEADA);
        assertThat(codificador.matches(Cenario.SENHA, usuarios.findById(usuario.getId()).orElseThrow().getSenha()))
                .isTrue();
    }
}
