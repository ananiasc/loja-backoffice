package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.SecaoListaDTO;
import br.com.ananias.lojabackoffice.service.SecaoService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class SecaoLazyDataModel extends GenericLazyDataModel<SecaoFiltroDTO, SecaoListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient SecaoService secaoService;

    public SecaoLazyDataModel(SecaoService secaoService) {
        super(SecaoListaDTO::getId);
        this.secaoService = secaoService;
    }

    @Override
    protected Page<SecaoListaDTO> buscar(SecaoFiltroDTO filtro) {
        return secaoService.buscaPaginada(filtro);
    }
}
