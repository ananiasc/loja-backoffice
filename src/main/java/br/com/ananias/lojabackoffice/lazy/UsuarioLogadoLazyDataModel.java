package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class UsuarioLogadoLazyDataModel extends GenericLazyDataModel<UsuarioLogadoFiltroDTO, UsuarioLogadoListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioLogadoService usuarioLogadoService;

    public UsuarioLogadoLazyDataModel(UsuarioLogadoService usuarioLogadoService) {
        super(UsuarioLogadoListaDTO::getLogin);
        this.usuarioLogadoService = usuarioLogadoService;
    }

    @Override
    protected Page<UsuarioLogadoListaDTO> buscar(UsuarioLogadoFiltroDTO filtro) {
        return usuarioLogadoService.buscaPaginada(filtro);
    }
}
