package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaForm;
import br.com.ananias.lojabackoffice.dto.CategoriaListaDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.CategoriaLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.CategoriaService;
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

@Component
@ViewScoped
@RequiredArgsConstructor
public class CategoriasBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Esta categoria foi alterada por outra pessoa. Abra-a de novo para continuar.";

    private final transient CategoriaService servico;
    private final transient Acesso acesso;

    @Getter
    private final CategoriaLazyDataModel categorias;
    @Getter
    private CategoriaFiltroDTO filtro;
    @Getter
    private CategoriaResumo selecionada;
    @Getter
    private CategoriaForm form;

    @PostConstruct
    public void inicializar() {
        filtro = new CategoriaFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        categorias.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(CategoriaListaDTO linha) {
        selecionada = null;
        try {
            selecionada = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void novo() {
        form = null;
        form = servico.paraIncluir();
    }

    public void alterar(CategoriaListaDTO linha) {
        form = null;
        try {
            form = servico.paraAlterar(linha.getId());
        } catch (NegocioException e) {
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
            form = null;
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

    public void excluir(CategoriaListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Categoria excluída.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    private void gravar() {
        if (form.isInclusao()) {
            servico.incluir(form);
            UtilMensagens.mensagemInfo("Categoria incluída.");
            return;
        }
        servico.alterar(form);
        UtilMensagens.mensagemInfo("Categoria alterada.");
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Categoria";
        }
        if (form.isInclusao()) {
            return "Nova categoria";
        }
        return "Alterar categoria";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.CATEGORIA_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.CATEGORIA_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.CATEGORIA_EXCLUIR);
    }
}
