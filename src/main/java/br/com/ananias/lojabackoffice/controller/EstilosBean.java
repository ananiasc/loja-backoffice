package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstiloForm;
import br.com.ananias.lojabackoffice.dto.EstiloListaDTO;
import br.com.ananias.lojabackoffice.dto.EstiloResumo;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.lazy.EstiloLazyDataModel;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.EstiloService;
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
import java.util.HashMap;
import java.util.Map;

@Component
@ViewScoped
@RequiredArgsConstructor
public class EstilosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String CONFLITO = "Este estilo foi alterado por outra pessoa. Abra-o de novo para continuar.";
    private static final byte[] SEM_IMAGEM = new byte[0];

    private final transient EstiloService servico;
    private final transient Acesso acesso;

    @Getter
    private final EstiloLazyDataModel estilos;
    @Getter
    private EstiloFiltroDTO filtro;
    @Getter
    private EstiloResumo selecionado;
    @Getter
    private EstiloForm form;
    private byte[] imagemDoSelecionado;
    private byte[] previaDaImagem;
    private Map<String, byte[]> miniaturas = new HashMap<>();

    @PostConstruct
    public void inicializar() {
        filtro = new EstiloFiltroDTO();
        pesquisar();
    }

    public void pesquisar() {
        miniaturas = new HashMap<>();
        estilos.setFiltro(filtro);
    }

    public void limpar() {
        inicializar();
    }

    public void visualizar(EstiloListaDTO linha) {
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
    }

    public void alterar(EstiloListaDTO linha) {
        form = null;
        previaDaImagem = null;
        try {
            form = servico.paraAlterar(linha.getId());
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
            miniaturas = new HashMap<>();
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

    public void excluir(EstiloListaDTO linha) {
        try {
            servico.excluir(linha.getId());
            UtilMensagens.mensagemInfo("Estilo excluído.");
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }
    }

    public boolean temMiniatura(EstiloListaDTO linha) {
        return miniaturaDe(linha).length > 0;
    }

    public StreamedContent miniatura(EstiloListaDTO linha) {
        return criarStream(miniaturaDe(linha));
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

    private byte[] miniaturaDe(EstiloListaDTO linha) {
        String nome = linha.getNomeDaImagem();
        if (nome == null) {
            return SEM_IMAGEM;
        }
        return miniaturas.computeIfAbsent(nome, chave -> servico.imagem(chave).orElse(SEM_IMAGEM));
    }

    private StreamedContent criarStream(byte[] arquivo) {
        if (arquivo == null || arquivo.length == 0) {
            return new DefaultStreamedContent();
        }
        return DefaultStreamedContent.builder()
                .stream(() -> new ByteArrayInputStream(arquivo))
                .contentType(TipoArquivoEnum.contentTypeDe(arquivo))
                .build();
    }

    private void gravar() {
        if (form.isInclusao()) {
            servico.incluir(form);
            UtilMensagens.mensagemInfo("Estilo incluído.");
            return;
        }
        servico.alterar(form);
        UtilMensagens.mensagemInfo("Estilo alterado.");
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Estilo";
        }
        if (form.isInclusao()) {
            return "Novo estilo";
        }
        return "Alterar estilo";
    }

    public boolean isPodeIncluir() {
        return acesso.tem(CodigoPermissao.ESTILO_INCLUIR);
    }

    public boolean isPodeAlterar() {
        return acesso.tem(CodigoPermissao.ESTILO_ALTERAR);
    }

    public boolean isPodeExcluir() {
        return acesso.tem(CodigoPermissao.ESTILO_EXCLUIR);
    }
}
