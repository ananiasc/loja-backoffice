package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioListaDTO;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.io.Serial;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class UsuarioLazyDataModel extends GenericLazyDataModel<UsuarioFiltroDTO, UsuarioListaDTO> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient UsuarioService usuarioService;

    public UsuarioLazyDataModel(UsuarioService usuarioService) {
        super(UsuarioListaDTO::getId);
        this.usuarioService = usuarioService;
    }

    @Override
    protected Page<UsuarioListaDTO> buscar(UsuarioFiltroDTO filtro) {
        return usuarioService.buscaPaginada(filtro);
    }
}
