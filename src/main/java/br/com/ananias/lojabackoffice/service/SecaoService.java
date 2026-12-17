package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO;
import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.SecaoForm;
import br.com.ananias.lojabackoffice.dto.SecaoListaDTO;
import br.com.ananias.lojabackoffice.dto.SecaoResumo;
import org.springframework.data.domain.Page;

import java.util.List;

public interface SecaoService {

    Page<SecaoListaDTO> buscaPaginada(SecaoFiltroDTO filtro);

    SecaoResumo detalhar(Long id);

    SecaoForm paraIncluir();

    SecaoForm paraAlterar(Long id);

    List<ProdutoDaSecaoDTO> produtosParaEscolha(Long id);

    Long incluir(SecaoForm form);

    void alterar(SecaoForm form);

    void excluir(Long id);
}
