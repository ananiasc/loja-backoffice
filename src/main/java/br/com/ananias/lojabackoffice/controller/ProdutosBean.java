package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoResumo;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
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
import org.primefaces.event.FileUploadEvent;
import org.primefaces.model.DefaultStreamedContent;
import org.primefaces.model.StreamedContent;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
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
    private List<OpcaoCategoria> categoriasAtivas = List.of();
    @Getter
    private ProdutoResumo selecionado;
    @Getter
    private ProdutoForm form;
    private byte[] imagemDoSelecionado;
    private byte[] previaDaImagem;

    @PostConstruct
    public void inicializar() {
        filtro = new ProdutoFiltroDTO();
        categorias = servico.categoriasDoFiltro();
        categoriasAtivas = servico.categoriasAtivas();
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
        imagemDoSelecionado = null;
        try {
            selecionado = servico.detalhar(linha.getId());
            imagemDoSelecionado = servico.imagem(selecionado.getNomeDaImagem()).orElse(null);
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public void novo() {
        form = null;
        previaDaImagem = null;
        form = servico.paraIncluir();
        categoriasAtivas = servico.categoriasAtivas();
    }

    public void alterar(ProdutoListaDTO linha) {
        form = null;
        previaDaImagem = null;
        try {
            form = servico.paraAlterar(linha.getId());
            categoriasAtivas = servico.categoriasAtivas();
            previaDaImagem = servico.imagem(form.getNomeDaImagem()).orElse(null);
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
            previaDaImagem = null;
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

    public void aoAnexarImagem(FileUploadEvent event) {
        if (form == null) {
            return;
        }
        try {
            servico.anexarImagem(form, event.getFile().getContent());
            previaDaImagem = form.getImagemNova().conteudo();
            UtilMensagens.mensagemInfo("Nova imagem carregada no rascunho. Ela será enviada ao salvar.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
        }
    }

    public StreamedContent getPreviaDaImagem() {
        return criarStream(previaDaImagem);
    }

    public StreamedContent getImagemDoSelecionado() {
        return criarStream(imagemDoSelecionado);
    }

    public boolean isTemPrevia() {
        return previaDaImagem != null;
    }

    public boolean isTemImagemNoSelecionado() {
        return imagemDoSelecionado != null;
    }

    public boolean isImagemNovaNoRascunho() {
        return form != null && form.getImagemNova() != null;
    }

    public int getLimiteImagem() {
        return TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM;
    }

    private StreamedContent criarStream(byte[] arquivo) {
        if (arquivo == null) {
            return new DefaultStreamedContent();
        }
        return DefaultStreamedContent.builder()
                .stream(() -> new ByteArrayInputStream(arquivo))
                .contentType(TipoArquivoEnum.contentTypeDe(arquivo))
                .build();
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
