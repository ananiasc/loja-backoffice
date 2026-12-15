package br.com.ananias.lojabackoffice.exception;

import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.faces.application.ViewExpiredException;
import jakarta.faces.context.ExceptionHandler;
import jakarta.faces.context.ExceptionHandlerWrapper;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.ExceptionQueuedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;

import java.io.IOException;
import java.util.Iterator;

public class TratadorDeExcecoes extends ExceptionHandlerWrapper {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeExcecoes.class);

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
                LOG.info("Ação negada: {}", Textos.paraLog(negado.getMessage()));
                redirecionar(contexto, SegurancaConst.URL_ACESSO_NEGADO);
                eventos.remove();
            } else if (causa(erro, NegocioException.class) instanceof NegocioException negocio) {
                Mensagens.erro(negocio.getMessage());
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
}
