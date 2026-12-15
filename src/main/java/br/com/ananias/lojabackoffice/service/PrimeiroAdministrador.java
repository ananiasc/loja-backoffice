package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
public class PrimeiroAdministrador implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(PrimeiroAdministrador.class);

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder codificador;
    private final String login;
    private final String senha;

    public PrimeiroAdministrador(UsuarioRepository usuarios, PerfilRepository perfis, PasswordEncoder codificador,
                                 @Value("${loja-bo.administrador.login:}") String login,
                                 @Value("${loja-bo.administrador.senha:}") String senha) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.codificador = codificador;
        this.login = login;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments argumentos) {
        if (usuarios.count() > 0) {
            return;
        }
        String normalizado = Textos.normalizarLogin(login);
        if (normalizado.isEmpty() || senha == null || senha.isEmpty()) {
            LOG.warn("Nenhum usuário cadastrado. Defina LOJA_BO_ADMIN_LOGIN e LOJA_BO_ADMIN_SENHA para criar o "
                    + "primeiro administrador.");
            return;
        }
        if (!Textos.loginValido(normalizado)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_LOGIN inválido: use de 3 a 60 caracteres entre letras sem "
                    + "acento, números, ponto, hífen, sublinhado ou @.");
        }
        if (!RegraDeSenha.atende(senha)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_SENHA não atende à regra. " + RegraDeSenha.DESCRICAO);
        }
        Perfil administrador = perfis.findFirstByAdministradorTrueOrderById()
                .orElseThrow(() -> new IllegalStateException("Perfil administrador não encontrado."));
        Usuario usuario = new Usuario(normalizado, "Administrador", codificador.encode(senha));
        usuario.trocarPerfis(Set.of(administrador));
        usuarios.save(usuario);
        LOG.info("Primeiro administrador criado com o login '{}'.", normalizado);
    }
}
