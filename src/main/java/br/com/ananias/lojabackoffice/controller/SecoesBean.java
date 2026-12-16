package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO;
import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.SecaoForm;
import br.com.ananias.lojabackoffice.dto.SecaoListaDTO;
import br.com.ananias.lojabackoffice.dto.SecaoResumo;
import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.SecaoLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.SecaoService;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.view.ViewScoped;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.primefaces.model.DualListModel;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ViewScoped
@RequiredArgsConstructor
public class SecoesBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Esta seção foi alterada por outra pessoa. Abra-a de novo para continuar.";

    private final transient SecaoService servico;
    private final transient Acesso acesso;

    @Getter
    private final SecaoLazyDataModel secoes;
    @Getter
    private SecaoFiltroDTO filtro;
    @Getter
    private SecaoResumo selecionada;
    @Getter
    private SecaoForm form;
    @Getter
    @Setter
    private DualListModel<Long> produtos = new DualListModel<>();

    private Map<Long, ProdutoDaSecaoDTO> produtosPorId = new LinkedHashMap<>();

    @PostConstruct
    public void inicializar() {
        filtro = new SecaoFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        secoes.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(SecaoListaDTO linha) {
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
        carregarProdutos();
    }

    public void alterar(SecaoListaDTO linha) {
        form = null;
        try {
            form = servico.paraAlterar(linha.getId());
            carregarProdutos();
        } catch (NegocioException e) {
            form = null;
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

    public void excluir(SecaoListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Seção excluída.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public ProdutoDaSecaoDTO produto(Long id) {
        return produtosPorId.get(id);
    }

    public String avisoDeExclusao(SecaoListaDTO linha) {
        String pergunta = "Deseja excluir a seção " + linha.getTitulo() + "?";
        if (linha.getQuantidadeDeProdutos() == 1) {
            return pergunta + " 1 produto será retirado dela; o produto não é apagado.";
        }
        if (linha.getQuantidadeDeProdutos() > 1) {
            return pergunta + " " + linha.getQuantidadeDeProdutos()
                    + " produtos serão retirados dela; os produtos não são apagados.";
        }
        return pergunta;
    }

    private void carregarProdutos() {
        produtosPorId = new LinkedHashMap<>();
        List<Long> naSecao = new ArrayList<>(form.getProdutos());
        List<Long> disponiveis = new ArrayList<>();
        for (ProdutoDaSecaoDTO produto : servico.produtosParaEscolha(form.getId())) {
            produtosPorId.put(produto.getId(), produto);
            if (produto.isDisponivel() && !naSecao.contains(produto.getId())) {
                disponiveis.add(produto.getId());
            }
        }
        produtos = new DualListModel<>(disponiveis, naSecao);
    }

    private void gravar() {
        form.setProdutos(new ArrayList<>());
        if (form.isDeProdutos()) {
            form.setProdutos(new ArrayList<>(produtos.getTarget()));
        }
        if (form.isInclusao()) {
            servico.incluir(form);
            UtilMensagens.mensagemInfo("Seção incluída.");
            return;
        }
        servico.alterar(form);
        UtilMensagens.mensagemInfo("Seção alterada.");
    }

    public TipoSecao[] getTipos() {
        return TipoSecao.values();
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Seção";
        }
        if (form.isInclusao()) {
            return "Nova seção";
        }
        return "Alterar seção";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.SECAO_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.SECAO_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.SECAO_EXCLUIR);
    }
}
