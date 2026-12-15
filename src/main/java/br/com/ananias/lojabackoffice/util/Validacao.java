package br.com.ananias.lojabackoffice.util;

import br.com.ananias.lojabackoffice.exception.NegocioException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class Validacao {

    private final Validator validator;

    public Validacao(Validator validator) {
        this.validator = validator;
    }

    public void conferir(Object objeto) {
        validator.validate(objeto).stream()
                .min(Comparator.comparing(violacao -> violacao.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .ifPresent(mensagem -> {
                    throw new NegocioException(mensagem);
                });
    }
}
