package br.com.ananias.lojabackoffice.config;

import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditor")
public class JpaConfig {

    @Bean
    AuditorAware<Long> auditor(Acesso acesso) {
        return () -> acesso.usuario().map(UsuarioLogado::getId);
    }
}
