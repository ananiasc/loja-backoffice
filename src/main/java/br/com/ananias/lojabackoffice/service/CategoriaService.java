package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaForm;
import br.com.ananias.lojabackoffice.dto.CategoriaListaDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaResumo;
import org.springframework.data.domain.Page;

public interface CategoriaService {

    Page<CategoriaListaDTO> buscaPaginada(CategoriaFiltroDTO filtro);

    CategoriaResumo detalhar(Long id);

    CategoriaForm paraIncluir();

    CategoriaForm paraAlterar(Long id);

    Long incluir(CategoriaForm form);

    void alterar(CategoriaForm form);

    void excluir(Long id);
}
