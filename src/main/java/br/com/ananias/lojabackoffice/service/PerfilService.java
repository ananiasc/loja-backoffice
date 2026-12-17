package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilListaDTO;
import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import org.springframework.data.domain.Page;

import java.util.Collection;
import java.util.List;

public interface PerfilService {

    Page<PerfilListaDTO> buscaPaginada(PerfilFiltroDTO filtro);

    PerfilResumo detalhar(Long id);

    PerfilForm paraIncluir();

    List<GrupoDePermissoes> permissoesDe(Long id);

    PerfilForm paraAlterar(Long id);

    List<GrupoDePermissoes> gruposParaEdicao(Long id);

    Long incluir(PerfilForm form, Collection<String> codigos);

    void alterar(PerfilForm form, Collection<String> codigos);

    void excluir(Long id);
}
