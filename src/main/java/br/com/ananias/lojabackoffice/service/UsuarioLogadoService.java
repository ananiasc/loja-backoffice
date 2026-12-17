package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import org.springframework.data.domain.Page;

public interface UsuarioLogadoService {

    Page<UsuarioLogadoListaDTO> buscaPaginada(UsuarioLogadoFiltroDTO filtro);

    void invalidarSessaoPorLogin(String login);

    void encerrarDoUsuarioAoConfirmar(Long usuarioId);
}
