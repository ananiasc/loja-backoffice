package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import br.com.ananias.lojabackoffice.service.PerfilService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class ListarPerfisBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient PerfilService servico;

    private String texto;
    private List<PerfilResumo> perfis = List.of();

    public ListarPerfisBean(PerfilService servico) {
        this.servico = servico;
    }

    @PostConstruct
    public void iniciar() {
        buscar();
    }

    public void buscar() {
        try {
            perfis = servico.listar(texto);
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void excluir(PerfilResumo perfil) {
        try {
            servico.excluir(perfil.getId());
            Mensagens.info("Perfil excluído.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
        buscar();
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public List<PerfilResumo> getPerfis() {
        return perfis;
    }
}
