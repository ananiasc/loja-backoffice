package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.dto.BaseLazyFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.OpcaoCategoria;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoResumo;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.event.ImagemDoProdutoTrocada;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.repository.CategoriaRepository;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.specifications.ProdutoSpecification;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class ProdutoService {

    public static final int LIMITE_ESTOQUE_BAIXO = 5;

    private static final String NAO_ENCONTRADO = "Produto não encontrado.";
    private static final String CONFLITO = "Este produto foi alterado por outra pessoa. Abra-o de novo para continuar.";
    private static final String CARACTERES_DO_SUFIXO = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int TAMANHO_DO_SUFIXO = 8;
    private static final int TAMANHO_MAXIMO_DO_SLUG = 150;
    private static final SecureRandom SORTEIO = new SecureRandom();

    private final ProdutoRepository produtos;
    private final CategoriaRepository categorias;
    private final Acesso acesso;
    private final Validator validator;
    private final ArquivoService arquivos;
    private final ImagemService imagens;
    private final ApplicationEventPublisher eventos;

    @Transactional(readOnly = true)
    public Page<ProdutoListaDTO> buscaPaginada(ProdutoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        conferir(filtro);
        return produtos.findAll(ProdutoSpecification.build(filtro), paginacao(filtro)).map(ProdutoListaDTO::new);
    }

    @Transactional(readOnly = true)
    public Page<ProdutoListaDTO> buscaPaginadaDoEstoqueBaixo(EstoqueBaixoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return produtos.findAll(ProdutoSpecification.estoqueAte(LIMITE_ESTOQUE_BAIXO), paginacao(filtro))
                .map(ProdutoListaDTO::new);
    }

    @Transactional(readOnly = true)
    public long totalDeProdutos() {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return produtos.count();
    }

    @Transactional(readOnly = true)
    public long itensEmEstoque() {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return produtos.somarEstoque();
    }

    @Transactional(readOnly = true)
    public BigDecimal valorEmEstoque() {
        acesso.exigir(CodigoPermissao.INICIO_VISUALIZAR);
        return produtos.somarValorEmEstoque();
    }

    @Transactional(readOnly = true)
    public List<OpcaoCategoria> categoriasDoFiltro() {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return categorias.listarParaSelect();
    }

    @Transactional(readOnly = true)
    public List<OpcaoCategoria> categoriasAtivas() {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return categorias.listarAtivasParaSelect();
    }

    @Transactional(readOnly = true)
    public ProdutoResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return new ProdutoResumo(encontrar(id));
    }

    public ProdutoForm paraIncluir() {
        acesso.exigir(CodigoPermissao.PRODUTO_INCLUIR);
        return new ProdutoForm();
    }

    @Transactional(readOnly = true)
    public ProdutoForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
        Produto produto = encontrar(id);
        ProdutoForm form = new ProdutoForm();
        form.setId(produto.getId());
        form.setVersao(produto.getVersao());
        form.setNome(produto.getNome());
        form.setDescricao(produto.getDescricao());
        form.setCategoriaId(produto.getCategoria().getId());
        form.setPreco(produto.getPreco());
        form.setPrecoOriginal(produto.getPrecoOriginal());
        form.setEstoque(produto.getEstoque());
        form.setAtivo(produto.isAtivo());
        form.setNomeDaImagem(ImagemService.nomeDe(produto.getImagemUrl()));
        return form;
    }

    public void anexarImagem(ProdutoForm form, byte[] conteudo) {
        exigirGravacao(form);
        form.setImagemNova(arquivos.higienizar(conteudo, TipoArquivoEnum.IMAGENS_DE_PRODUTO));
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> imagem(String nome) {
        acesso.exigir(CodigoPermissao.PRODUTO_VISUALIZAR);
        return imagens.buscar(nome);
    }

    public Long incluir(ProdutoForm form) {
        acesso.exigir(CodigoPermissao.PRODUTO_INCLUIR);
        conferir(form);
        Produto produto = new Produto();
        preencher(produto, form);
        enviarImagemNova(produto, form);
        return produtos.saveAndFlush(produto).getId();
    }

    public void alterar(ProdutoForm form) {
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
        Produto produto = encontrar(form.getId());
        if (!Objects.equals(produto.getVersao(), form.getVersao())) {
            throw new NegocioException(CONFLITO);
        }
        conferir(form);
        preencher(produto, form);
        enviarImagemNova(produto, form);
        produtos.flush();
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.PRODUTO_EXCLUIR);
        Produto produto = encontrar(id);
        produtos.secoesDoProduto(produto.getId()).ifPresent(secoes -> {
            throw new NegocioException("Este produto está na seção " + secoes + ". Retire-o da seção ou inative-o.");
        });
        String imagem = ImagemService.nomeDe(produto.getImagemUrl());
        produtos.delete(produto);
        produtos.flush();
        if (imagem != null) {
            eventos.publishEvent(new ImagemDoProdutoTrocada(null, imagem));
        }
    }

    private void preencher(Produto produto, ProdutoForm form) {
        exigirPrecoOriginalMaior(form);
        Categoria categoria = categorias.findById(form.getCategoriaId())
                .orElseThrow(() -> new NegocioException("Categoria não encontrada."));
        if (!categoria.isAtivo()) {
            throw new NegocioException("Categoria inativa. Escolha outra.");
        }
        produto.setNome(form.getNome().strip());
        produto.setDescricao(form.getDescricao().strip());
        produto.setCategoria(categoria);
        produto.setPreco(form.getPreco());
        produto.setPrecoOriginal(form.getPrecoOriginal());
        produto.setEstoque(form.getEstoque());
        produto.setAtivo(form.isAtivo());
    }

    private void exigirGravacao(ProdutoForm form) {
        if (form.isInclusao()) {
            acesso.exigir(CodigoPermissao.PRODUTO_INCLUIR);
            return;
        }
        acesso.exigir(CodigoPermissao.PRODUTO_ALTERAR);
    }

    private void enviarImagemNova(Produto produto, ProdutoForm form) {
        ArquivoHigienizado nova = form.getImagemNova();
        if (nova == null) {
            return;
        }
        String antiga = ImagemService.nomeDe(produto.getImagemUrl());
        String nome = slug(produto.getNome()) + "-" + sufixo() + "." + nova.tipo().getExtensao();
        produto.setImagemUrl(imagens.enviar(nome, nova));
        eventos.publishEvent(new ImagemDoProdutoTrocada(nome, antiga));
    }

    private static String slug(String nome) {
        String slug = CategoriaService.slug(nome);
        if (slug.length() > TAMANHO_MAXIMO_DO_SLUG) {
            slug = slug.substring(0, TAMANHO_MAXIMO_DO_SLUG).replaceAll("-+$", "");
        }
        if (slug.isEmpty()) {
            return "produto";
        }
        return slug;
    }

    private static String sufixo() {
        StringBuilder sufixo = new StringBuilder(TAMANHO_DO_SUFIXO);
        for (int posicao = 0; posicao < TAMANHO_DO_SUFIXO; posicao++) {
            sufixo.append(CARACTERES_DO_SUFIXO.charAt(SORTEIO.nextInt(CARACTERES_DO_SUFIXO.length())));
        }
        return sufixo.toString();
    }

    private static void exigirPrecoOriginalMaior(ProdutoForm form) {
        if (form.getPrecoOriginal() == null) {
            return;
        }
        if (form.getPrecoOriginal().compareTo(form.getPreco()) <= 0) {
            throw new NegocioException("O preço original deve ser maior que o preço.");
        }
    }

    private Produto encontrar(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADO);
        }
        return produtos.buscarComCategoria(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADO));
    }

    private static Pageable paginacao(BaseLazyFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("nome"));
        return PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);
    }

    private void conferir(Object objeto) {
        validator.validate(objeto).stream()
                .min(Comparator.comparing(violacao -> violacao.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .ifPresent(mensagem -> {
                    throw new NegocioException(mensagem);
                });
    }
}
