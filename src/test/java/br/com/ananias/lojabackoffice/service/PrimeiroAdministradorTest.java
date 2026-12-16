package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.support.EntidadesEmMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrimeiroAdministradorTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private PerfilRepository perfis;

    private final BCryptPasswordEncoder codificador = new BCryptPasswordEncoder(SegurancaConst.CUSTO_BCRYPT);
    private PrimeiroAdministrador primeiro;

    @BeforeEach
    void montar() {
        primeiro = new PrimeiroAdministrador(usuarios, perfis, codificador);
    }

    @Test
    void bancoVazioCriaOAdministradorComBcrypt12() {
        Perfil administrador = EntidadesEmMemoria.perfilAdministrador();
        when(usuarios.count()).thenReturn(0L);
        when(perfis.findFirstByAdministradorTrueOrderById()).thenReturn(Optional.of(administrador));
        configurar(" Admin ", "Admin12345");

        primeiro.run(null);

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(salvo.capture());
        assertThat(salvo.getValue().getLogin()).isEqualTo("admin");
        assertThat(salvo.getValue().getSenha()).startsWith("$2a$12$");
        assertThat(codificador.matches("Admin12345", salvo.getValue().getSenha())).isTrue();
        assertThat(salvo.getValue().getPerfis()).containsExactly(administrador);
    }

    @Test
    void comUsuarioCadastradoOuSemVariaveisNaoCria() {
        when(usuarios.count()).thenReturn(1L);
        configurar("admin", "Admin12345");
        primeiro.run(null);

        when(usuarios.count()).thenReturn(0L);
        configurar("", "");
        primeiro.run(null);

        verify(usuarios, never()).save(any());
    }

    @Test
    void senhaForaDaRegraImpedeASubida() {
        when(usuarios.count()).thenReturn(0L);
        configurar("admin", "fraca");

        assertThatThrownBy(() -> primeiro.run(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("LOJA_BO_ADMIN_SENHA");
        verify(usuarios, never()).save(any());
    }

    private void configurar(String login, String senha) {
        ReflectionTestUtils.setField(primeiro, "login", login);
        ReflectionTestUtils.setField(primeiro, "senha", senha);
    }
}
