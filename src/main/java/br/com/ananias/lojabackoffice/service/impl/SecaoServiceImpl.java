package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ProdutoDaSecaoDTO;
import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.SecaoForm;
import br.com.ananias.lojabackoffice.dto.SecaoListaDTO;
import br.com.ananias.lojabackoffice.dto.SecaoResumo;
import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.model.Secao;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.repository.SecaoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.service.SecaoService;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.specifications.SecaoSpecification;
import br.com.ananias.lojabackoffice.util.SlugUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class SecaoServiceImpl implements SecaoService {

    private static final String NAO_ENCONTRADA = "Seção não encontrada.";
    private static final String CONFLITO = "Esta seção foi alterada por outra pessoa. Abra-a de novo para continuar.";

    private final SecaoRepository secoes;
    private final ProdutoRepository produtos;
    private final Acesso acesso;
    private final Validator validator;

    @Transactional(readOnly = true)
    @Override
    public Page<SecaoListaDTO> buscaPaginada(SecaoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.SECAO_VISUALIZAR);
        conferir(filtro);
        Page<Secao> pagina = secoes.findAll(SecaoSpecification.build(filtro), paginacao(filtro));
        Map<Long, Long> quantidades = quantidadesDe(pagina.map(Secao::getId).getContent());
        return pagina.map(secao -> new SecaoListaDTO(secao, quantidades.getOrDefault(secao.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    @Override
    public SecaoResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.SECAO_VISUALIZAR);
        Secao secao = encontrar(id);
        return new SecaoResumo(secao, secoes.listarProdutos(secao.getId()));
    }

    @Override
    public SecaoForm paraIncluir() {
        acesso.exigir(CodigoPermissao.SECAO_INCLUIR);
        return new SecaoForm();
    }

    @Transactional(readOnly = true)
    @Override
    public SecaoForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.SECAO_ALTERAR);
        Secao secao = encontrar(id);
        SecaoForm form = new SecaoForm();
        form.setId(secao.getId());
        form.setVersao(secao.getVersao());
        form.setTitulo(secao.getTitulo());
        form.setTipo(secao.getTipo());
        form.setOrdem(secao.getOrdem());
        form.setAtiva(secao.isAtiva());
        form.setProdutos(secoes.listarProdutos(secao.getId()).stream().map(ProdutoDaSecaoDTO::getId).toList());
        return form;
    }

    @Transactional(readOnly = true)
    @Override
    public List<ProdutoDaSecaoDTO> produtosParaEscolha(Long id) {
        if (id == null) {
            acesso.exigir(CodigoPermissao.SECAO_INCLUIR);
        } else {
            acesso.exigir(CodigoPermissao.SECAO_ALTERAR);
        }
        return produtos.listarParaSecao(id);
    }

    @Override
    public Long incluir(SecaoForm form) {
        acesso.exigir(CodigoPermissao.SECAO_INCLUIR);
        conferir(form);
        String titulo = form.getTitulo().strip();
        exigirTipoLivre(form.getTipo());
        String slug = SlugUtil.slugLimitado(titulo);
        if (slug.isEmpty()) {
            throw new NegocioException("O título precisa ter ao menos uma letra ou número.");
        }
        if (secoes.existsBySlug(slug)) {
            throw new NegocioException("Já existe uma seção com o endereço \"" + slug + "\". Escolha outro título.");
        }
        Secao secao = new Secao();
        secao.setTitulo(titulo);
        secao.setSlug(slug);
        secao.setTipo(form.getTipo());
        secao.setOrdem(form.getOrdem());
        secao.setAtiva(form.isAtiva());
        secao.trocarProdutos(produtosEscolhidos(secao, form.getProdutos()));
        return secoes.saveAndFlush(secao).getId();
    }

    @Override
    public void alterar(SecaoForm form) {
        acesso.exigir(CodigoPermissao.SECAO_ALTERAR);
        Secao secao = encontrarComItens(form.getId());
        if (!Objects.equals(secao.getVersao(), form.getVersao())) {
            throw new NegocioException(CONFLITO);
        }
        form.setTipo(secao.getTipo());
        conferir(form);
        secao.setTitulo(form.getTitulo().strip());
        secao.setOrdem(form.getOrdem());
        secao.setAtiva(form.isAtiva());
        secao.trocarProdutos(produtosEscolhidos(secao, form.getProdutos()));
        secoes.flush();
    }

    @Override
    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.SECAO_EXCLUIR);
        Secao secao = encontrarComItens(id);
        secao.retirarProdutos();
        secoes.flush();
        secoes.delete(secao);
        secoes.flush();
    }

    private List<Produto> produtosEscolhidos(Secao secao, List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        if (!secao.getTipo().isProdutos()) {
            throw new NegocioException("Só seções do tipo Produtos têm produtos escolhidos.");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new NegocioException("Um produto foi escolhido mais de uma vez.");
        }
        Map<Long, Produto> encontrados = produtos.buscarComCategoria(ids).stream()
                .collect(Collectors.toMap(Produto::getId, Function.identity()));
        List<Produto> naOrdem = new ArrayList<>();
        for (Long id : ids) {
            Produto produto = encontrados.get(id);
            if (produto == null) {
                throw new NegocioException("Um dos produtos escolhidos não existe mais. Abra a seção de novo.");
            }
            exigirDisponivel(secao, produto);
            naOrdem.add(produto);
        }
        return naOrdem;
    }

    private static void exigirDisponivel(Secao secao, Produto produto) {
        if (secao.temProduto(produto.getId())) {
            return;
        }
        if (!produto.isAtivo() || !produto.getCategoria().isAtivo()) {
            throw new NegocioException("O produto " + produto.getNome()
                    + " está inativo ou numa categoria inativa e não pode entrar na seção.");
        }
    }

    private void exigirTipoLivre(TipoSecao tipo) {
        if (!tipo.isProdutos() && secoes.existsByTipo(tipo)) {
            throw new NegocioException("Já existe uma seção do tipo " + tipo.getDescricao()
                    + ". A página inicial mostra só uma; altere a que existe.");
        }
    }

    private Map<Long, Long> quantidadesDe(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return secoes.contarProdutos(ids).stream()
                .collect(Collectors.toMap(QuantidadeDeProdutosDTO::getId, QuantidadeDeProdutosDTO::getQuantidade));
    }

    private Secao encontrar(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADA);
        }
        return secoes.findById(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADA));
    }

    private Secao encontrarComItens(Long id) {
        if (id == null) {
            throw new NegocioException(NAO_ENCONTRADA);
        }
        return secoes.buscarComItens(id).orElseThrow(() -> new NegocioException(NAO_ENCONTRADA));
    }

    private static Pageable paginacao(SecaoFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("ordem", "id"));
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
