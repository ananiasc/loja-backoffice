package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrimeiroAdministrador implements ApplicationRunner {

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder codificador;

    @Value("${loja-bo.administrador.login:}")
    private String login;

    @Value("${loja-bo.administrador.senha:}")
    private String senha;

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        if (usuarios.count() > 0) {
            return;
        }
        String normalizado = Usuario.normalizarLogin(login);
        if (normalizado.isEmpty() || senha == null || senha.isEmpty()) {
            log.warn("Nenhum usuário cadastrado. Defina LOJA_BO_ADMIN_LOGIN e LOJA_BO_ADMIN_SENHA para criar o "
                    + "primeiro administrador.");
            return;
        }
        if (!Usuario.loginValido(normalizado)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_LOGIN inválido: use de 3 a 60 caracteres entre letras sem "
                    + "acento, números, ponto, hífen, sublinhado ou @.");
        }
        if (!RegraDeSenha.atende(senha)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_SENHA não atende à regra. " + RegraDeSenha.DESCRICAO);
        }
        Perfil administrador = perfis.findFirstByAdministradorTrueOrderById()
                .orElseThrow(() -> new IllegalStateException("Perfil administrador não encontrado."));
        Usuario usuario = new Usuario(normalizado, "Administrador");
        usuario.trocarSenha(codificador.encode(senha));
        usuario.trocarPerfis(Set.of(administrador));
        usuarios.save(usuario);
        log.info("Primeiro administrador criado com o login '{}'.", normalizado);
    }
}
