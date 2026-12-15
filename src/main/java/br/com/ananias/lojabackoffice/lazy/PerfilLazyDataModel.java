package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilListaDTO;
import br.com.ananias.lojabackoffice.service.PerfilService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class PerfilLazyDataModel extends GenericLazyDataModel<PerfilFiltroDTO, PerfilListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient PerfilService perfilService;

    public PerfilLazyDataModel(PerfilService perfilService) {
        super(PerfilListaDTO::getId);
        this.perfilService = perfilService;
    }

    @Override
    protected Page<PerfilListaDTO> buscar(PerfilFiltroDTO filtro) {
        return perfilService.buscaPaginada(filtro);
    }
}
