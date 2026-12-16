package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ClienteListaDTO;
import br.com.ananias.lojabackoffice.dto.ClienteResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.ClienteLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.ClienteService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;

@Component
@ViewScoped
@RequiredArgsConstructor
public class ClientesBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ClienteService servico;
    private final transient Acesso acesso;

    @Getter
    private final ClienteLazyDataModel clientes;
    @Getter
    private ClienteFiltroDTO filtro;
    @Getter
    private ClienteResumo selecionado;
    @Getter
    private ClienteListaDTO clienteABloquear;
    @Getter
    @Setter
    private String motivo;

    @PostConstruct
    public void inicializar() {
        filtro = new ClienteFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        clientes.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(ClienteListaDTO linha) {
        selecionado = null;
        try {
            selecionado = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void prepararBloqueio(ClienteListaDTO linha) {
        clienteABloquear = linha;
        motivo = null;
    }

    public void bloquear() {
        if (clienteABloquear == null) {
            return;
        }
        try {
            servico.bloquear(clienteABloquear.getId(), motivo);
            UtilMensagens.mensagemInfo("Cliente bloqueado.");
            clienteABloquear = null;
            motivo = null;
        } catch (NegocioException e) {
            UtilMensagens.mensagemComponenteEspecifico(UtilMensagens.COMPONENTE_DO_MODAL, e.getMessage(),
                    FacesMessage.SEVERITY_ERROR);
            FacesUtil.validationFailed();
        }
    }

    public void desbloquear(ClienteListaDTO linha) {
        try {
            servico.desbloquear(linha.getId());
            UtilMensagens.mensagemInfo("Cliente desbloqueado.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public boolean isPodeBloquear() {
        return acesso.tem(CodigoPermissao.CLIENTE_BLOQUEAR);
    }
}
