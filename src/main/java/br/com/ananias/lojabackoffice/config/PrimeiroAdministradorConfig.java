package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PrimeiroAdministradorConfig implements ApplicationRunner {

    private final UsuarioService usuarios;

    @Value("${loja-bo.administrador.login:}")
    private String login;

    @Value("${loja-bo.administrador.senha:}")
    private String senha;

    @Override
    public void run(ApplicationArguments argumentos) {
        usuarios.criarPrimeiroAdministrador(login, senha);
    }
}
