package br.com.ananias.lojabackoffice.exception;

import br.com.ananias.lojabackoffice.security.SegurancaConst;
import org.springframework.security.authentication.AuthenticationServiceException;

public class ServicoOcupadoException extends AuthenticationServiceException {

    public ServicoOcupadoException() {
        super(SegurancaConst.MENSAGEM_OCUPADO);
    }
}
