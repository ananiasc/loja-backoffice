package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.UsuarioLogadoLazyDataModel;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;

@Component
@ViewScoped
@RequiredArgsConstructor
public class UsuariosLogadosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioLogadoService servico;

    @Getter
    private final UsuarioLogadoLazyDataModel sessoes;

    @Getter
    private UsuarioLogadoFiltroDTO filtro;

    @PostConstruct
    public void inicializar() {
        filtro = new UsuarioLogadoFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        sessoes.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void encerrar(UsuarioLogadoListaDTO linha) {
        try {
            servico.invalidarSessaoPorLogin(linha.getLogin());
            UtilMensagens.mensagemInfo("Sessões de " + linha.getLogin() + " encerradas.");
            pesquisar();
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }
}
