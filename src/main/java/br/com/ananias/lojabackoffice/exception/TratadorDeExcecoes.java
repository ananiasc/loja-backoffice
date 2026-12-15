package br.com.ananias.lojabackoffice.exception;

import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.faces.application.ViewExpiredException;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerWrapper;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ExceptionQueuedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;

import java.io.IOException;
import java.util.Iterator;
import java.util.regex.Pattern;

@Slf4j
public class TratadorDeExcecoes extends ExceptionHandlerWrapper {

    private static final Pattern CARACTERE_DE_CONTROLE = Pattern.compile("\\p{Cntrl}");
    private static final int LIMITE_NO_LOG = 80;

    public TratadorDeExcecoes(ExceptionHandler original) {
        super(original);
    }

    @Override
    public void handle() {
        FacesContext contexto = FacesContext.getCurrentInstance();
        Iterator<ExceptionQueuedEvent> eventos = getUnhandledExceptionQueuedEvents().iterator();
        while (eventos.hasNext()) {
            Throwable erro = eventos.next().getContext().getException();
            if (causa(erro, AccessDeniedException.class) instanceof AccessDeniedException negado) {
                log.info("Ação negada: {}", paraLog(negado.getMessage()));
                redirecionar(contexto, SegurancaConst.URL_ACESSO_NEGADO);
                eventos.remove();
            } else if (causa(erro, NegocioException.class) instanceof NegocioException negocio) {
                UtilMensagens.mensagemError(negocio.getMessage());
                FacesUtil.validationFailed();
                eventos.remove();
            } else if (causa(erro, ViewExpiredException.class) instanceof ViewExpiredException expirada) {
                redirecionar(contexto, expirada.getViewId());
                eventos.remove();
            }
        }
        getWrapped().handle();
    }

    private static void redirecionar(FacesContext contexto, String caminho) {
        ExternalContext externo = contexto.getExternalContext();
        if (externo.isResponseCommitted()) {
            return;
        }
        try {
            externo.redirect(externo.getRequestContextPath() + caminho);
            contexto.responseComplete();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Throwable causa(Throwable erro, Class<? extends Throwable> tipo) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (tipo.isInstance(atual)) {
                return atual;
            }
            if (atual.getCause() == atual) {
                break;
            }
        }
        return null;
    }

    private static String paraLog(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = CARACTERE_DE_CONTROLE.matcher(texto).replaceAll("_");
        if (limpo.length() > LIMITE_NO_LOG) {
            return limpo.substring(0, LIMITE_NO_LOG) + "…";
        }
        return limpo;
    }
}
