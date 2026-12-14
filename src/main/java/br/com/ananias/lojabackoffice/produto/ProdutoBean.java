package br.com.ananias.lojabackoffice.produto;

import jakarta.annotation.PostConstruct;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ViewScoped
public class ProdutoBean {

    private final ProdutoService service;

    private List<Produto> produtos;
    private Produto selecionado = new Produto();

    public ProdutoBean(ProdutoService service) {
        this.service = service;
    }

    @PostConstruct
    public void carregar() {
        produtos = new ArrayList<>(service.listar());
    }

    public void novo() {
        selecionado = new Produto();
    }

    public void editar(Produto produto) {
        selecionado = produto.copiar();
    }

    public void salvar() {
        service.salvar(selecionado);
        carregar();
        informar("Produto salvo");
    }

    public void excluir(Produto produto) {
        service.excluir(produto.getId());
        carregar();
        informar("Produto excluído");
    }

    private void informar(String mensagem) {
        FacesContext.getCurrentInstance()
                .addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, mensagem, null));
    }

    public List<Produto> getProdutos() {
        return produtos;
    }

    public Produto getSelecionado() {
        return selecionado;
    }
}
