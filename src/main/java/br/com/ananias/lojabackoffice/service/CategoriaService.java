package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaForm;
import br.com.ananias.lojabackoffice.dto.CategoriaListaDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaResumo;
import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.repository.CategoriaRepository;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.specifications.CategoriaSpecification;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class CategoriaService {

    public static final int TAMANHO_MAXIMO_DO_SLUG = 80;

    private static final String NAO_ENCONTRADA = "Categoria não encontrada.";
    private static final String CONFLITO = "Esta categoria foi alterada por outra pessoa. Abra-a de novo para continuar.";

    private final CategoriaRepository categorias;
    private final ProdutoRepository produtos;
    private final Acesso acesso;
    private final Validator validator;

    @Transactional(readOnly = true)
    public Page<CategoriaListaDTO> buscaPaginada(CategoriaFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.CATEGORIA_VISUALIZAR);
        conferir(filtro);
        Page<Categoria> pagina = categorias.findAll(CategoriaSpecification.build(filtro), paginacao(filtro));
        Map<Long, Long> quantidades = quantidadesDe(pagina.map(Categoria::getId).getContent());
        return pagina.map(categoria -> new CategoriaListaDTO(categoria,
                quantidades.getOrDefault(categoria.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public CategoriaResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.CATEGORIA_VISUALIZAR);
        Categoria categoria = encontrar(id);
        return new CategoriaResumo(categoria, produtos.countByCategoriaId(categoria.getId()));
    }

    public CategoriaForm paraIncluir() {
        acesso.exigir(CodigoPermissao.CATEGORIA_INCLUIR);
        return new CategoriaForm();
    }

    @Transactional(readOnly = true)
    public CategoriaForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.CATEGORIA_ALTERAR);
        Categoria categoria = encontrar(id);
        CategoriaForm form = new CategoriaForm();
        form.setId(categoria.getId());
        form.setVersao(categoria.getVersao());
        form.setNome(categoria.getNome());
        form.setAtivo(categoria.isAtivo());
        return form;
    }

    public Long incluir(CategoriaForm form) {
        acesso.exigir(CodigoPermissao.CATEGORIA_INCLUIR);
        conferir(form);
        String nome = form.getNome().strip();
        exigirNomeLivre(nome, null);
        String slug = slugLimitado(nome);
        if (slug.isEmpty()) {
            throw new NegocioException("O nome precisa ter ao menos uma letra ou número.");
        }
        if (categorias.existsBySlug(slug)) {
            throw new NegocioException("Já existe uma categoria com o endereço \"" + slug + "\". Escolha outro nome.");
        }
        Categoria categoria = new Categoria();
        categoria.setNome(nome);
        categoria.setSlug(slug);
        categoria.setAtivo(form.isAtivo());
        return categorias.saveAndFlush(categoria).getId();
    }

    public void alterar(CategoriaForm form) {
        acesso.exigir(CodigoPermissao.CATEGORIA_ALTERAR);
        Categoria categoria = encontrar(form.getId());
        if (!Objects.equals(categoria.getVersao(), form.getVersao())) {
            throw new NegocioException(CONFLITO);
        }
        conferir(form);
        String nome = form.getNome().strip();
        exigirNomeLivre(nome, categoria.getId());
        categoria.setNome(nome);
        categoria.setAtivo(form.isAtivo());
        categorias.flush();
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.CATEGORIA_EXCLUIR);
        Categoria categoria = encontrar(id);
        if (produtos.existsByCategoriaId(categoria.getId())) {
            throw new NegocioException("Há produtos nesta categoria. Mova-os ou inative a categoria.");
        }
        categorias.delete(categoria);
        categorias.flush();
    }

    public static String slugLimitado(String texto) {
        String slug = slug(texto);
        if (slug.length() > TAMANHO_MAXIMO_DO_SLUG) {
            return slug.substring(0, TAMANHO_MAXIMO_DO_SLUG).replaceAll("-+$", "");
        }
        return slug;
    }

    public static String slug(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
    }

    private void exigirNomeLivre(String nome, Long id) {
        if (categorias.existeNome(nome, id)) {
            throw new NegocioException("Já existe uma categoria com este nome.");
        }
    }

    private Map<Long, Long> quantidadesDe(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return produtos.contarPorCategoria(ids).stream()
                .collect(Collectors.toMap(QuantidadeDeProdutosDTO::getId,
                        QuantidadeDeProdutosDTO::getQuantidade));
    }

    private Categoria encontrar(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADA);
        }
        return categorias.findById(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADA));
    }

    private static Pageable paginacao(CategoriaFiltroDTO filtro) {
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
