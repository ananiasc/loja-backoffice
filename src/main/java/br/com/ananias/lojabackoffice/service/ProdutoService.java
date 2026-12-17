package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoResumo;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProdutoService {

    Page<ProdutoListaDTO> buscaPaginada(ProdutoFiltroDTO filtro);

    Page<ProdutoListaDTO> buscaPaginadaDoEstoqueBaixo(EstoqueBaixoFiltroDTO filtro);

    long totalDeProdutos();

    long itensEmEstoque();

    BigDecimal valorEmEstoque();

    List<OpcaoCategoria> categoriasDoFiltro();

    List<OpcaoCategoria> categoriasAtivas();

    ProdutoResumo detalhar(Long id);

    ProdutoForm paraIncluir();

    ProdutoForm paraAlterar(Long id);

    void anexarImagem(ProdutoForm form, byte[] conteudo);

    Optional<byte[]> imagem(String nome);

    Long incluir(ProdutoForm form);

    void alterar(ProdutoForm form);

    void excluir(Long id);
}
