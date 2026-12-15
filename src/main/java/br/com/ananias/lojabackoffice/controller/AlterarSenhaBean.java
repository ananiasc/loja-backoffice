package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.TrocaDeSenhaForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.service.MinhaSenhaService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
@RequiredArgsConstructor
public class AlterarSenhaBean {

    private final MinhaSenhaService servico;

    @Getter
    private final TrocaDeSenhaForm form = new TrocaDeSenhaForm();

    public void alterar() {
        try {
            servico.alterar(form);
            UtilMensagens.mensagemInfo("Senha alterada. As outras sessões abertas com o seu usuário foram encerradas.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public String getRegraDeSenha() {
        return RegraDeSenha.DESCRICAO;
    }
}
