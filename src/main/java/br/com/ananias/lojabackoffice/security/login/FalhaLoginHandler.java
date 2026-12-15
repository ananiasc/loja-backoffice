package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.security.RedirecionamentoJsf;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;

public class FalhaLoginHandler implements AuthenticationFailureHandler {

    private final RedirecionamentoJsf redirecionamento = new RedirecionamentoJsf();

    @Override
    public void onAuthenticationFailure(HttpServletRequest requisicao, HttpServletResponse resposta,
                                        AuthenticationException excecao) throws IOException {
        String login = Usuario.normalizarLogin(requisicao.getParameter(SegurancaConst.PARAMETRO_USUARIO));
        if (Usuario.loginValido(login)) {
            requisicao.getSession().setAttribute(SegurancaConst.ATRIBUTO_ULTIMO_LOGIN, login);
        }
        String motivo = "credenciais";
        if (excecao instanceof AuthenticationServiceException) {
            motivo = "ocupado";
        }
        redirecionamento.sendRedirect(requisicao, resposta, SegurancaConst.URL_LOGIN + "?erro=" + motivo);
    }
}
