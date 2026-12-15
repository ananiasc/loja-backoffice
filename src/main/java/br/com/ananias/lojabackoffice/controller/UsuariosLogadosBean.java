package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.util.Mensagens;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.service.SessoesService;
import br.com.ananias.lojabackoffice.service.SessoesService.SessaoAberta;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class UsuariosLogadosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient SessoesService servico;

    private List<SessaoAberta> sessoes = List.of();

    public UsuariosLogadosBean(SessoesService servico) {
        this.servico = servico;
    }

    @PostConstruct
    public void atualizar() {
        sessoes = servico.listar();
    }

    public void encerrar(SessaoAberta sessao) {
        try {
            servico.encerrar(sessao.getChave());
            Mensagens.info("Sessão de " + sessao.getLogin() + " encerrada.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
        atualizar();
    }

    public List<SessaoAberta> getSessoes() {
        return sessoes;
    }
}
