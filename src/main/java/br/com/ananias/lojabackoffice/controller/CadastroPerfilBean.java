package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.service.PerfilService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class CadastroPerfilBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient PerfilService servico;

    private Long id;
    private PerfilForm form;
    private List<GrupoDePermissoes> grupos;

    public CadastroPerfilBean(PerfilService servico) {
        this.servico = servico;
    }

    public String carregar() {
        if (form != null) {
            return null;
        }
        try {
            form = id == null ? new PerfilForm() : servico.paraAlterar(id);
            grupos = servico.gruposParaEdicao(id);
            return null;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            Mensagens.manterAposRedirecionar();
            return "/app/perfil/listar?faces-redirect=true";
        }
    }

    public String salvar() {
        List<String> codigos = grupos.stream().flatMap(grupo -> grupo.getSelecionados().stream()).toList();
        try {
            Long salvo;
            if (form.isInclusao()) {
                salvo = servico.incluir(form, codigos);
                Mensagens.info("Perfil incluído.");
            } else {
                servico.alterar(form, codigos);
                salvo = form.getId();
                Mensagens.info("Perfil alterado.");
            }
            Mensagens.manterAposRedirecionar();
            return "/app/perfil/visualizar?faces-redirect=true&id=" + salvo;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            return null;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PerfilForm getForm() {
        return form;
    }

    public List<GrupoDePermissoes> getGrupos() {
        return grupos;
    }
}
