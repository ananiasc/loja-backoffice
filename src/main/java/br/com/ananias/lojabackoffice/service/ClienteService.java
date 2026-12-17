package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ClienteFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ClienteListaDTO;
import br.com.ananias.lojabackoffice.dto.ClienteResumo;
import org.springframework.data.domain.Page;

public interface ClienteService {

    Page<ClienteListaDTO> buscaPaginada(ClienteFiltroDTO filtro);

    ClienteResumo detalhar(Long id);

    void bloquear(Long id, String motivo);

    void desbloquear(Long id);
}
