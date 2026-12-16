package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaListaDTO;
import br.com.ananias.lojabackoffice.service.CategoriaService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class CategoriaLazyDataModel extends GenericLazyDataModel<CategoriaFiltroDTO, CategoriaListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient CategoriaService categoriaService;

    public CategoriaLazyDataModel(CategoriaService categoriaService) {
        super(CategoriaListaDTO::getId);
        this.categoriaService = categoriaService;
    }

    @Override
    protected Page<CategoriaListaDTO> buscar(CategoriaFiltroDTO filtro) {
        return categoriaService.buscaPaginada(filtro);
    }
}
