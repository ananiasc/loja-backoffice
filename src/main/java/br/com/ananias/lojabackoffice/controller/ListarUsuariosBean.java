package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.service.UsuarioService;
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
public class ListarUsuariosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioService servico;

    private String texto;
    private String situacao = "ATIVOS";
    private List<UsuarioResumo> usuarios = List.of();

    public ListarUsuariosBean(UsuarioService servico) {
        this.servico = servico;
    }

    @PostConstruct
    public void iniciar() {
        buscar();
    }

    public void buscar() {
        try {
            usuarios = servico.listar(texto, switch (situacao == null ? "" : situacao) {
                case "ATIVOS" -> Boolean.TRUE;
                case "INATIVOS" -> Boolean.FALSE;
                default -> null;
            });
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void excluir(UsuarioResumo usuario) {
        try {
            servico.excluir(usuario.getId());
            Mensagens.info("Usuário excluído.");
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

    public String getSituacao() {
        return situacao;
    }

    public void setSituacao(String situacao) {
        this.situacao = situacao;
    }

    public List<UsuarioResumo> getUsuarios() {
        return usuarios;
    }
}
