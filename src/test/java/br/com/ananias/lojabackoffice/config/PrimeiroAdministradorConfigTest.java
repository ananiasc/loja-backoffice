package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PrimeiroAdministradorConfigTest {

    @Mock
    private UsuarioService usuarios;

    @InjectMocks
    private PrimeiroAdministradorConfig primeiro;

    @Test
    void passaAsVariaveisDoAmbienteAoServiceNaSubida() {
        ReflectionTestUtils.setField(primeiro, "login", " Admin ");
        ReflectionTestUtils.setField(primeiro, "senha", "Admin12345");

        primeiro.run(null);

        verify(usuarios).criarPrimeiroAdministrador(" Admin ", "Admin12345");
    }
}
