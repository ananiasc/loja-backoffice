package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.CategoriaFiltroDTO;
import br.com.ananias.lojabackoffice.dto.CategoriaForm;
import br.com.ananias.lojabackoffice.dto.CategoriaListaDTO;
import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.categoria;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.naVersao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.sair;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CategoriaServiceImplTest {

    @Mock
    private CategoriaRepository categorias;

    @Mock
    private ProdutoRepository produtos;

    private CategoriaServiceImpl servico;

    @BeforeEach
    void montar() {
        servico = new CategoriaServiceImpl(categorias, produtos, new Acesso(),
                Validation.buildDefaultValidatorFactory().getValidator());
        when(categorias.saveAndFlush(any(Categoria.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @AfterEach
    void limpar() {
        sair();
    }

    @Test
    void inclusaoGeraOSlugDoNomeSemAcentoEComHifens() {
        entrarCom(CodigoPermissao.CATEGORIA_INCLUIR);
        CategoriaForm form = form("  Calçados & Acessórios   de Verão ");
        form.setAtivo(false);

        servico.incluir(form);

        Categoria gravada = gravada();
        assertThat(gravada.getNome()).isEqualTo("Calçados & Acessórios   de Verão");
        assertThat(gravada.getSlug()).isEqualTo("calcados-acessorios-de-verao");
        assertThat(gravada.isAtivo()).isFalse();
    }

    @Test
    void slugRepetidoOuNomeSemLetrasSaoRecusados() {
        entrarCom(CodigoPermissao.CATEGORIA_INCLUIR);
        when(categorias.existsBySlug("camisetas")).thenReturn(true);

        assertThatThrownBy(() -> servico.incluir(form("Camisetas!"))).isInstanceOf(NegocioException.class)
                .hasMessageContaining("\"camisetas\"");
        assertThatThrownBy(() -> servico.incluir(form("&&&"))).isInstanceOf(NegocioException.class)
                .hasMessageContaining("letra ou número");
        verify(categorias, never()).saveAndFlush(any(Categoria.class));

        servico.incluir(form("x".repeat(80)));
        assertThat(gravada().getSlug()).hasSize(80);
    }

    @Test
    void nomeRepetidoSemDiferenciarMaiusculasERecusado() {
        entrarCom(CodigoPermissao.CATEGORIA_INCLUIR, CodigoPermissao.CATEGORIA_ALTERAR);
        when(categorias.existeNome(eq("BERMUDAS"), any())).thenReturn(true);
        Categoria existente = cadastrada("Shorts");

        assertThatThrownBy(() -> servico.incluir(form("BERMUDAS"))).isInstanceOf(NegocioException.class)
                .hasMessage("Já existe uma categoria com este nome.");
        CategoriaForm alteracao = servico.paraAlterar(existente.getId());
        alteracao.setNome("BERMUDAS");
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(NegocioException.class)
                .hasMessage("Já existe uma categoria com este nome.");
        verify(categorias).existeNome("BERMUDAS", existente.getId());
        assertThat(existente.getNome()).isEqualTo("Shorts");
        verify(categorias, never()).saveAndFlush(any(Categoria.class));
    }

    @Test
    void validacaoDoNomeBateComATabela() {
        entrarCom(CodigoPermissao.CATEGORIA_INCLUIR);

        for (String invalido : List.of(" ", "x".repeat(81), "a\u0000b")) {
            assertThatThrownBy(() -> servico.incluir(form(invalido))).isInstanceOf(NegocioException.class);
        }
        verify(categorias, never()).saveAndFlush(any(Categoria.class));
    }

    @Test
    void alteracaoMudaNomeESituacaoMasNuncaOSlug() {
        entrarCom(CodigoPermissao.CATEGORIA_ALTERAR);
        Categoria existente = cadastrada("Camisetas");
        existente.setSlug("camisetas");
        CategoriaForm form = servico.paraAlterar(existente.getId());
        form.setNome("Camisetas e regatas");
        form.setAtivo(false);

        servico.alterar(form);

        assertThat(existente.getNome()).isEqualTo("Camisetas e regatas");
        assertThat(existente.isAtivo()).isFalse();
        assertThat(existente.getSlug()).isEqualTo("camisetas");
        verify(categorias, never()).existsBySlug(anyString());
        verify(categorias).flush();
    }

    @Test
    void conflitoDeVersaoNaoAlteraNada() {
        entrarCom(CodigoPermissao.CATEGORIA_ALTERAR);
        Categoria existente = cadastrada("Camisetas");
        CategoriaForm form = servico.paraAlterar(existente.getId());
        naVersao(existente, 1L);
        form.setNome("Mudada depois");

        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("alterada por outra pessoa");
        assertThat(existente.getNome()).isEqualTo("Camisetas");
        verify(categorias, never()).flush();
    }

    @Test
    void categoriaComProdutoNaoEExcluidaESemProdutoE() {
        entrarCom(CodigoPermissao.CATEGORIA_EXCLUIR);
        Categoria comProduto = cadastrada("Camisetas");
        Categoria vazia = cadastrada("Bonés");
        when(produtos.existsByCategoriaId(comProduto.getId())).thenReturn(true);

        assertThatThrownBy(() -> servico.excluir(comProduto.getId())).isInstanceOf(NegocioException.class)
                .hasMessage("Há produtos nesta categoria. Mova-os ou inative a categoria.");
        verify(categorias, never()).delete(comProduto);

        servico.excluir(vazia.getId());
        verify(categorias).delete(vazia);
    }

    @Test
    void cadaAcaoExigeASuaPermissaoNoServidor() {
        entrarCom(CodigoPermissao.CATEGORIA_VISUALIZAR);
        Categoria existente = cadastrada("Camisetas");
        CategoriaForm alteracao = form("Outra");
        alteracao.setId(existente.getId());
        alteracao.setVersao(existente.getVersao());

        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form("Nova"))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        verify(categorias, never()).saveAndFlush(any(Categoria.class));
        verify(categorias, never()).delete(any(Categoria.class));
        assertThat(existente.getNome()).isEqualTo("Camisetas");

        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR);
        assertThatThrownBy(() -> servico.buscaPaginada(new CategoriaFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(existente.getId())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listagemTrazAQuantidadeDeProdutosDeCadaCategoria() {
        entrarCom(CodigoPermissao.CATEGORIA_VISUALIZAR);
        Categoria camisetas = cadastrada("Camisetas");
        Categoria bones = cadastrada("Bonés");
        when(categorias.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(camisetas, bones)));
        when(produtos.contarPorCategoria(List.of(camisetas.getId(), bones.getId())))
                .thenReturn(List.of(new QuantidadeDeProdutosDTO(camisetas.getId(), 3L)));
        when(produtos.countByCategoriaId(camisetas.getId())).thenReturn(3L);

        List<CategoriaListaDTO> lista = servico.buscaPaginada(new CategoriaFiltroDTO()).getContent();

        assertThat(lista).extracting(CategoriaListaDTO::getQuantidadeDeProdutos).containsExactly(3L, 0L);
        assertThat(servico.detalhar(camisetas.getId()).getQuantidadeDeProdutos()).isEqualTo(3L);
    }

    private Categoria cadastrada(String nome) {
        Categoria categoria = categoria(nome);
        when(categorias.findById(categoria.getId())).thenReturn(Optional.of(categoria));
        return categoria;
    }

    private Categoria gravada() {
        ArgumentCaptor<Categoria> gravada = ArgumentCaptor.forClass(Categoria.class);
        verify(categorias, atLeastOnce()).saveAndFlush(gravada.capture());
        return gravada.getValue();
    }

    private static CategoriaForm form(String nome) {
        CategoriaForm form = new CategoriaForm();
        form.setNome(nome);
        return form;
    }

    private static void entrarCom(CodigoPermissao... codigos) {
        comoUsuario(usuario(perfil(codigos)));
    }
}
