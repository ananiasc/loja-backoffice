package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;

@Component
@ViewScoped
public class VisualizarUsuarioBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioService servico;

    private Long id;
    private UsuarioResumo usuario;

    public VisualizarUsuarioBean(UsuarioService servico) {
        this.servico = servico;
    }

    public String carregar() {
        try {
            usuario = servico.detalhar(id);
            return null;
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
            Mensagens.manterAposRedirecionar();
            return "/app/usuario/listar?faces-redirect=true";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UsuarioResumo getUsuario() {
        return usuario;
    }
}
