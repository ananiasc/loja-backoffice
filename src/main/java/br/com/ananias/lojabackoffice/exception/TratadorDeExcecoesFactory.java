package br.com.ananias.lojabackoffice.exception;

import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerFactory;

public class TratadorDeExcecoesFactory extends ExceptionHandlerFactory {

    public TratadorDeExcecoesFactory(ExceptionHandlerFactory original) {
        super(original);
    }

    @Override
    public ExceptionHandler getExceptionHandler() {
        return new TratadorDeExcecoes(getWrapped().getExceptionHandler());
    }
}
