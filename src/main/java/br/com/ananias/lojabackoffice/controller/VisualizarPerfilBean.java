package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.PerfilResumo;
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
public class VisualizarPerfilBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient PerfilService servico;

    private Long id;
    private PerfilResumo perfil;
    private List<GrupoDePermissoes> grupos;

    public VisualizarPerfilBean(PerfilService servico) {
        this.servico = servico;
    }

    public String carregar() {
        try {
            perfil = servico.detalhar(id);
            grupos = servico.permissoesDe(id);
            return null;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            Mensagens.manterAposRedirecionar();
            return "/app/perfil/listar?faces-redirect=true";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PerfilResumo getPerfil() {
        return perfil;
    }

    public List<GrupoDePermissoes> getGrupos() {
        return grupos;
    }
}
