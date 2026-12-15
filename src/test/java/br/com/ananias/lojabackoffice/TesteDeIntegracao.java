package br.com.ananias.lojabackoffice;

import br.com.ananias.lojabackoffice.support.BancoDeTeste;
import br.com.ananias.lojabackoffice.support.Cenario;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({BancoDeTeste.class, Cenario.class})
@ActiveProfiles("test")
public @interface TesteDeIntegracao {

    String ADMIN = "admin";
    String SENHA_ADMIN = "Admin12345";
}
