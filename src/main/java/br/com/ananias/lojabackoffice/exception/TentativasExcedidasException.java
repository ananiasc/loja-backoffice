package br.com.ananias.lojabackoffice.exception;

import br.com.ananias.lojabackoffice.security.SegurancaConst;
import org.springframework.security.core.AuthenticationException;

public class TentativasExcedidasException extends AuthenticationException {

    public TentativasExcedidasException() {
        super(SegurancaConst.MENSAGEM_MUITAS_TENTATIVAS);
    }
}
