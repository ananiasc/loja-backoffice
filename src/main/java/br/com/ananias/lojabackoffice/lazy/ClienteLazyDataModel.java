package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ClienteListaDTO;
import br.com.ananias.lojabackoffice.service.ClienteService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class ClienteLazyDataModel extends GenericLazyDataModel<ClienteFiltroDTO, ClienteListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ClienteService clienteService;

    public ClienteLazyDataModel(ClienteService clienteService) {
        super(ClienteListaDTO::getId);
        this.clienteService = clienteService;
    }

    @Override
    protected Page<ClienteListaDTO> buscar(ClienteFiltroDTO filtro) {
        return clienteService.buscaPaginada(filtro);
    }
}
