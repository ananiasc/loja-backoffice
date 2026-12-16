package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilListaDTO;
import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.PerfilLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.PerfilService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
@RequiredArgsConstructor
public class PerfisBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este perfil foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final transient PerfilService servico;
    private final transient Acesso acesso;

    @Getter
    private final PerfilLazyDataModel perfis;
    @Getter
    private PerfilFiltroDTO filtro;
    @Getter
    private PerfilResumo selecionado;
    @Getter
    private List<GrupoDePermissoes> gruposDoSelecionado = List.of();
    @Getter
    private PerfilForm form;
    @Getter
    private List<GrupoDePermissoes> grupos = List.of();

    @PostConstruct
    public void inicializar() {
        filtro = new PerfilFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        perfis.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(PerfilListaDTO linha) {
        selecionado = null;
        gruposDoSelecionado = List.of();
        try {
            selecionado = servico.detalhar(linha.getId());
            gruposDoSelecionado = servico.permissoesDe(linha.getId());
        } catch (NegocioException e) {
            selecionado = null;
            gruposDoSelecionado = List.of();
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void novo() {
        limparCadastro();
        form = servico.paraIncluir();
        grupos = servico.gruposParaEdicao(null);
    }

    public void alterar(PerfilListaDTO linha) {
        limparCadastro();
        try {
            form = servico.paraAlterar(linha.getId());
            grupos = servico.gruposParaEdicao(form.getId());
        } catch (NegocioException e) {
            limparCadastro();
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void salvar() {
        if (form == null) {
            return;
        }
        try {
            gravar();
            limparCadastro();
        } catch (NegocioException e) {
            UtilMensagens.mensagemComponenteEspecifico(UtilMensagens.COMPONENTE_DO_MODAL, e.getMessage(),
                    FacesMessage.SEVERITY_ERROR);
            FacesUtil.validationFailed();
        } catch (OptimisticLockingFailureException e) {
            UtilMensagens.mensagemComponenteEspecifico(UtilMensagens.COMPONENTE_DO_MODAL, CONFLITO,
                    FacesMessage.SEVERITY_ERROR);
            FacesUtil.validationFailed();
        }
    }

    public void excluir(PerfilListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Perfil excluído.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    private void gravar() {
        List<String> codigos = grupos.stream().flatMap(grupo -> grupo.getSelecionados().stream()).toList();
        if (form.isInclusao()) {
            servico.incluir(form, codigos);
            UtilMensagens.mensagemInfo("Perfil incluído.");
            return;
        }
        servico.alterar(form, codigos);
        UtilMensagens.mensagemInfo("Perfil alterado.");
    }

    private void limparCadastro() {
        form = null;
        grupos = List.of();
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Perfil";
        }
        if (form.isInclusao()) {
            return "Novo perfil";
        }
        return "Alterar perfil";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.PERFIL_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.PERFIL_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.PERFIL_EXCLUIR);
    }
}
