package br.com.ananias.lojabackoffice.controller;

import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import br.com.ananias.lojabackoffice.util.Mensagens;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import org.springframework.stereotype.Component;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Component
@ViewScoped
public class ProdutosBean implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ProdutoService servico;
    private final transient Acesso acesso;

    private List<Produto> produtos = List.of();
    private Produto selecionado;
    private Produto form;

    public ProdutosBean(ProdutoService servico, Acesso acesso) {
        this.servico = servico;
        this.acesso = acesso;
    }

    @PostConstruct
    public void carregar() {
        produtos = servico.listar();
    }

    public void visualizar(Produto linha) {
        try {
            selecionado = servico.detalhar(linha.getId());
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
    }

    public void novo() {
        form = servico.paraIncluir();
    }

    public void alterar(Produto linha) {
        try {
            form = servico.paraAlterar(linha.getId());
        } catch (NegocioException e) {
            form = null;
            Mensagens.erro(e.getMessage());
        }
    }

    public void salvar() {
        if (form == null) {
            return;
        }
        try {
            gravar();
            form = null;
            carregar();
        } catch (NegocioException e) {
            Mensagens.erroNoModal(e.getMessage());
        }
    }

    public void excluir(Produto linha) {
        try {
            servico.excluir(linha.getId());
            Mensagens.info("Produto excluído.");
        } catch (NegocioException e) {
            Mensagens.erro(e.getMessage());
        }
        carregar();
    }

    private void gravar() {
        if (form.getId() == null) {
            servico.incluir(form);
            Mensagens.info("Produto incluído.");
            return;
        }
        servico.alterar(form);
        Mensagens.info("Produto alterado.");
    }

    public String getTituloDoCadastro() {
        if (form == null) {
            return "Produto";
        }
        if (form.getId() == null) {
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

    public List<Produto> getProdutos() {
        return produtos;
    }

    public Produto getSelecionado() {
        return selecionado;
    }

    public Produto getForm() {
        return form;
    }
}
