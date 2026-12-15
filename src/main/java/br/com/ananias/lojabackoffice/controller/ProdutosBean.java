package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.ProdutoLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.ProdutoService;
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
public class ProdutosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este produto foi alterado por outra pessoa. Abra-o de novo para continuar.";

    private final transient ProdutoService servico;
    private final transient Acesso acesso;

    @Getter
    private final ProdutoLazyDataModel produtos;
    @Getter
    private ProdutoFiltroDTO filtro;
    @Getter
    private List<OpcaoCategoria> categorias = List.of();
    @Getter
    private ProdutoResumo selecionado;
    @Getter
    private ProdutoForm form;

    @PostConstruct
    public void inicializar() {
        filtro = new ProdutoFiltroDTO();
        categorias = servico.categorias();
        pesquisar();
    }

    public void pesquisar() {
        produtos.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(ProdutoListaDTO linha) {
        selecionado = null;
        try {
            selecionado = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void novo() {
        form = null;
        form = servico.paraIncluir();
    }

    public void alterar(ProdutoListaDTO linha) {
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

    public void excluir(ProdutoListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Produto excluído.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    private void gravar() {
        if (form.isInclusao()) {
            servico.incluir(form);
            UtilMensagens.mensagemInfo("Produto incluído.");
            return;
        }
        servico.alterar(form);
        UtilMensagens.mensagemInfo("Produto alterado.");
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Produto";
        }
        if (form.isInclusao()) {
            return "Novo produto";
        }
        return "Alterar produto";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.PRODUTO_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.PRODUTO_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.PRODUTO_EXCLUIR);
    }
}
