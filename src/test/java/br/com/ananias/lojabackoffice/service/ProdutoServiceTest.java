package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.repository.CategoriaRepository;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import jakarta.validation.Validation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.categoria;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.naVersao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.produto;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.sair;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private CategoriaRepository categorias;

    private final Categoria camisetas = categoria("Camisetas");
    private final Categoria bermudas = categoria("Bermudas");
    private ProdutoService servico;

    @BeforeEach
    void montar() {
        servico = new ProdutoService(produtos, categorias, new Acesso(),
                Validation.buildDefaultValidatorFactory().getValidator());
        when(categorias.findById(camisetas.getId())).thenReturn(Optional.of(camisetas));
        when(categorias.findById(bermudas.getId())).thenReturn(Optional.of(bermudas));
        when(produtos.saveAndFlush(any(Produto.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @AfterEach
    void limpar() {
        sair();
    }

    @Test
    void incluiNoBancoComACategoriaEscolhidaEONomeSemEspacos() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm form = formValido();
        form.setNome("  Camiseta lisa  ");

        servico.incluir(form);

        ArgumentCaptor<Produto> gravado = ArgumentCaptor.forClass(Produto.class);
        verify(produtos).saveAndFlush(gravado.capture());
        assertThat(gravado.getValue().getNome()).isEqualTo("Camiseta lisa");
        assertThat(gravado.getValue().getCategoria()).isSameAs(camisetas);
        assertThat(gravado.getValue().getPrecoOriginal()).isEqualByComparingTo("79.90");
        assertThat(gravado.getValue().getEstoque()).isEqualTo(4);
    }

    @Test
    void validacaoDoCadastroBateComATabela() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm semNome = formValido();
        semNome.setNome(" ");
        ProdutoForm nomeLongo = formValido();
        nomeLongo.setNome("x".repeat(121));
        ProdutoForm descricaoLonga = formValido();
        descricaoLonga.setDescricao("x".repeat(2001));
        ProdutoForm estoqueNegativo = formValido();
        estoqueNegativo.setEstoque(-1);
        ProdutoForm precoZero = formValido();
        precoZero.setPreco(BigDecimal.ZERO);
        ProdutoForm semCategoria = formValido();
        semCategoria.setCategoriaId(null);

        for (ProdutoForm invalido : List.of(semNome, nomeLongo, descricaoLonga, estoqueNegativo, precoZero,
                semCategoria)) {
            assertThatThrownBy(() -> servico.incluir(invalido)).isInstanceOf(NegocioException.class);
        }
        verify(produtos, never()).saveAndFlush(any(Produto.class));
    }

    @Test
    void precoOriginalPrecisaSerMaiorQueOPreco() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm igual = formValido();
        igual.setPrecoOriginal(igual.getPreco());

        assertThatThrownBy(() -> servico.incluir(igual))
                .isInstanceOf(NegocioException.class)
                .hasMessageContaining("preço original");
        verify(produtos, never()).saveAndFlush(any(Produto.class));

        ProdutoForm semPrecoOriginal = formValido();
        semPrecoOriginal.setPrecoOriginal(null);
        servico.incluir(semPrecoOriginal);
        verify(produtos).saveAndFlush(any(Produto.class));
    }

    @Test
    void categoriaInexistenteNaoGrava() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm form = formValido();
        form.setCategoriaId(9_999_999L);

        assertThatThrownBy(() -> servico.incluir(form)).isInstanceOf(NegocioException.class)
                .hasMessage("Categoria não encontrada.");
        verify(produtos, never()).saveAndFlush(any(Produto.class));
    }

    @Test
    void alteraOsCamposDoProdutoDoBanco() {
        entrarCom(CodigoPermissao.PRODUTO_ALTERAR);
        Produto existente = cadastrado(camisetas);
        ProdutoForm form = servico.paraAlterar(existente.getId());
        form.setNome("Bermuda");
        form.setCategoriaId(bermudas.getId());
        form.setAtivo(false);

        servico.alterar(form);

        assertThat(existente.getNome()).isEqualTo("Bermuda");
        assertThat(existente.getCategoria()).isSameAs(bermudas);
        assertThat(existente.isAtivo()).isFalse();
        verify(produtos).flush();
    }

    @Test
    void conflitoDeVersaoNaoAlteraNada() {
        entrarCom(CodigoPermissao.PRODUTO_ALTERAR);
        Produto existente = cadastrado(camisetas);
        String nomeOriginal = existente.getNome();
        ProdutoForm form = servico.paraAlterar(existente.getId());
        naVersao(existente, 1L);
        form.setNome("Mudado depois");

        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("alterado por outra pessoa");
        assertThat(existente.getNome()).isEqualTo(nomeOriginal);
        verify(produtos, never()).flush();
    }

    @Test
    void produtoInexistenteNaoAbreNemAltera() {
        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR, CodigoPermissao.PRODUTO_ALTERAR);
        ProdutoForm fantasma = formValido();
        fantasma.setId(9_999_999L);

        assertThatThrownBy(() -> servico.detalhar(9_999_999L)).isInstanceOf(NegocioException.class);
        assertThatThrownBy(() -> servico.detalhar(null)).isInstanceOf(NegocioException.class);
        assertThatThrownBy(() -> servico.alterar(fantasma)).isInstanceOf(NegocioException.class);
    }

    @Test
    void produtoEmSecaoDaPaginaInicialNaoEExcluido() {
        entrarCom(CodigoPermissao.PRODUTO_EXCLUIR);
        Produto emSecao = cadastrado(camisetas);
        Produto livre = cadastrado(camisetas);
        when(produtos.estaEmSecao(emSecao.getId())).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(emSecao.getId())).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Inative");
        verify(produtos, never()).delete(emSecao);

        servico.excluir(livre.getId());
        verify(produtos).delete(livre);
    }

    @Test
    void cadaAcaoExigeASuaPermissaoNoServidor() {
        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR);
        Produto existente = cadastrado(camisetas);
        ProdutoForm alteracao = formValido();
        alteracao.setId(existente.getId());
        alteracao.setVersao(existente.getVersao());

        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(formValido())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        verify(produtos, never()).saveAndFlush(any(Produto.class));
        verify(produtos, never()).delete(any(Produto.class));

        entrarCom(CodigoPermissao.INICIO_VISUALIZAR);
        assertThatThrownBy(() -> servico.buscaPaginada(new ProdutoFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.categorias()).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listagemEEstoqueBaixoVemDoBancoComACategoria() {
        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR, CodigoPermissao.INICIO_VISUALIZAR);
        Produto existente = cadastrado(bermudas);
        Page<Produto> pagina = new PageImpl<>(List.of(existente));
        when(produtos.findAll(any(Specification.class), any(Pageable.class))).thenReturn(pagina);

        Page<ProdutoListaDTO> lista = servico.buscaPaginada(new ProdutoFiltroDTO());
        Page<ProdutoListaDTO> estoqueBaixo = servico.buscaPaginadaDoEstoqueBaixo(new EstoqueBaixoFiltroDTO());

        assertThat(lista.getContent()).extracting(ProdutoListaDTO::getCategoria).containsExactly("Bermudas");
        assertThat(estoqueBaixo.getContent()).extracting(ProdutoListaDTO::getId).containsExactly(existente.getId());

        ProdutoFiltroDTO filtroInvalido = new ProdutoFiltroDTO();
        filtroInvalido.setNome("a\u0000b");
        assertThatThrownBy(() -> servico.buscaPaginada(filtroInvalido)).isInstanceOf(NegocioException.class);
    }

    private Produto cadastrado(Categoria categoria) {
        Produto produto = produto(categoria);
        when(produtos.buscarComCategoria(produto.getId())).thenReturn(Optional.of(produto));
        return produto;
    }

    private ProdutoForm formValido() {
        ProdutoForm form = new ProdutoForm();
        form.setNome("Camiseta");
        form.setDescricao("Camiseta de algodão");
        form.setCategoriaId(camisetas.getId());
        form.setPreco(new BigDecimal("59.90"));
        form.setPrecoOriginal(new BigDecimal("79.90"));
        form.setEstoque(4);
        return form;
    }

    private static void entrarCom(CodigoPermissao... codigos) {
        comoUsuario(usuario(perfil(codigos)));
    }
}
