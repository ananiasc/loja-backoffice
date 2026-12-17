package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstiloForm;
import br.com.ananias.lojabackoffice.dto.EstiloListaDTO;
import br.com.ananias.lojabackoffice.dto.EstiloResumo;
import org.springframework.data.domain.Page;

import java.util.Optional;

public interface EstiloService {

    Page<EstiloListaDTO> buscaPaginada(EstiloFiltroDTO filtro);

    EstiloResumo detalhar(Long id);

    EstiloForm paraIncluir();

    EstiloForm paraAlterar(Long id);

    void anexarImagem(EstiloForm form, byte[] conteudo);

    Optional<byte[]> imagem(String nome);

    Long incluir(EstiloForm form);

    void alterar(EstiloForm form);

    void excluir(Long id);
}
