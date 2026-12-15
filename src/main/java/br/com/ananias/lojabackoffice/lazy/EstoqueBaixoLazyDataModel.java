package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.service.ProdutoService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class EstoqueBaixoLazyDataModel extends GenericLazyDataModel<EstoqueBaixoFiltroDTO, ProdutoListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ProdutoService produtoService;

    public EstoqueBaixoLazyDataModel(ProdutoService produtoService) {
        super(ProdutoListaDTO::getId);
        this.produtoService = produtoService;
    }

    @Override
    protected Page<ProdutoListaDTO> buscar(EstoqueBaixoFiltroDTO filtro) {
        return produtoService.buscaPaginadaDoEstoqueBaixo(filtro);
    }
}
