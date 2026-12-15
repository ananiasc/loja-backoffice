package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.exception.ServicoOcupadoException;
import br.com.ananias.lojabackoffice.exception.TentativasExcedidasException;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.security.RedirecionamentoJsf;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;

public class FalhaLoginHandler implements AuthenticationFailureHandler {

    private final RedirecionamentoJsf redirecionamento = new RedirecionamentoJsf();

    @Override
    public void onAuthenticationFailure(HttpServletRequest requisicao, HttpServletResponse resposta,
                                        AuthenticationException excecao) throws IOException {
        String login = Textos.normalizarLogin(requisicao.getParameter(SegurancaConst.PARAMETRO_USUARIO));
        if (Textos.loginValido(login)) {
            requisicao.getSession().setAttribute(SegurancaConst.ATRIBUTO_ULTIMO_LOGIN, login);
        }
        String motivo = switch (excecao) {
            case TentativasExcedidasException ignorada -> "tentativas";
            case ServicoOcupadoException ignorada -> "ocupado";
            default -> "credenciais";
        };
        redirecionamento.sendRedirect(requisicao, resposta, SegurancaConst.URL_LOGIN + "?erro=" + motivo);
    }
}
