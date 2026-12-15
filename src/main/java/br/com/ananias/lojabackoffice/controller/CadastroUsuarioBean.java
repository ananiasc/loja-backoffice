package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class CadastroUsuarioBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioService servico;

    private Long id;
    private UsuarioForm form;
    private List<OpcaoPerfil> opcoes;
    private List<String> fixos;

    public CadastroUsuarioBean(UsuarioService servico) {
        this.servico = servico;
    }

    public String carregar() {
        if (form != null) {
            return null;
        }
        try {
            form = id == null ? new UsuarioForm() : servico.paraAlterar(id);
            opcoes = servico.opcoesDePerfil();
            fixos = servico.perfisFixos(id);
            return null;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            Mensagens.manterAposRedirecionar();
            return "/app/usuario/listar?faces-redirect=true";
        }
    }

    public String salvar() {
        try {
            Long salvo;
            if (form.isInclusao()) {
                salvo = servico.incluir(form);
                Mensagens.info("Usuário incluído.");
            } else {
                servico.alterar(form);
                salvo = form.getId();
                Mensagens.info("Usuário alterado.");
            }
            Mensagens.manterAposRedirecionar();
            return "/app/usuario/visualizar?faces-redirect=true&id=" + salvo;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            return null;
        }
    }

    public String getRegraDeSenha() {
        return RegraDeSenha.DESCRICAO;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UsuarioForm getForm() {
        return form;
    }

    public List<OpcaoPerfil> getOpcoes() {
        return opcoes;
    }

    public List<String> getFixos() {
        return fixos;
    }
}
