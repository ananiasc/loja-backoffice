package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.security.Pagina;
import br.com.ananias.lojabackoffice.security.RedirecionamentoJsf;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

public class SucessoLoginHandler implements AuthenticationSuccessHandler {

    private final RedirecionamentoJsf redirecionamento = new RedirecionamentoJsf();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest requisicao, HttpServletResponse resposta,
                                        Authentication autenticacao) throws IOException {
        HttpSession sessao = requisicao.getSession(false);
        if (sessao != null) {
            sessao.removeAttribute(SegurancaConst.ATRIBUTO_ULTIMO_LOGIN);
        }
        redirecionamento.sendRedirect(requisicao, resposta, Pagina.entradaDe(autenticacao).getCaminho());
    }
}
