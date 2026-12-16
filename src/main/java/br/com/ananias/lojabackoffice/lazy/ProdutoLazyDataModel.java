package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class ProdutoLazyDataModel extends GenericLazyDataModel<ProdutoFiltroDTO, ProdutoListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ProdutoService produtoService;

    public ProdutoLazyDataModel(ProdutoService produtoService) {
        super(ProdutoListaDTO::getId);
        this.produtoService = produtoService;
    }

    @Override
    protected Page<ProdutoListaDTO> buscar(ProdutoFiltroDTO filtro) {
        return produtoService.buscaPaginada(filtro);
    }
}
