package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstiloListaDTO;
import br.com.ananias.lojabackoffice.service.EstiloService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class EstiloLazyDataModel extends GenericLazyDataModel<EstiloFiltroDTO, EstiloListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient EstiloService estiloService;

    public EstiloLazyDataModel(EstiloService estiloService) {
        super(EstiloListaDTO::getId);
        this.estiloService = estiloService;
    }

    @Override
    protected Page<EstiloListaDTO> buscar(EstiloFiltroDTO filtro) {
        return estiloService.buscaPaginada(filtro);
    }
}
