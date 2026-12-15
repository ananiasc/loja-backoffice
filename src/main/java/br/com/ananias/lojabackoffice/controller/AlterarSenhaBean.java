package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.service.MinhaSenhaService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
public class AlterarSenhaBean {

    private final MinhaSenhaService servico;

    @NotBlank(message = "Informe a senha atual")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String atual;

    @NotBlank(message = "Informe a nova senha")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String nova;

    @NotBlank(message = "Confirme a nova senha")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String confirmacao;

    public AlterarSenhaBean(MinhaSenhaService servico) {
        this.servico = servico;
    }

    public void alterar() {
        try {
            servico.alterar(atual, nova, confirmacao);
            Mensagens.info("Senha alterada. As outras sessões abertas com o seu usuário foram encerradas.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public String getRegraDeSenha() {
        return RegraDeSenha.DESCRICAO;
    }

    public String getAtual() {
        return atual;
    }

    public void setAtual(String atual) {
        this.atual = atual;
    }

    public String getNova() {
        return nova;
    }

    public void setNova(String nova) {
        this.nova = nova;
    }

    public String getConfirmacao() {
        return confirmacao;
    }

    public void setConfirmacao(String confirmacao) {
        this.confirmacao = confirmacao;
    }
}
