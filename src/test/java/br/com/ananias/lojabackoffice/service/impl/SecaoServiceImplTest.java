package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.QuantidadeDeProdutosDTO;
import br.com.ananias.lojabackoffice.dto.SecaoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.SecaoForm;
import br.com.ananias.lojabackoffice.dto.SecaoListaDTO;
import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.model.Secao;
import br.com.ananias.lojabackoffice.model.SecaoProduto;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.repository.SecaoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import jakarta.validation.Validation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.categoria;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.naVersao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.perfil;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.produto;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.sair;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.secao;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.usuario;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SecaoServiceImplTest {

    @Mock
    private SecaoRepository secoes;

    @Mock
    private ProdutoRepository produtos;

    private SecaoServiceImpl servico;

    private final List<Produto> catalogo = new ArrayList<>();

    @BeforeEach
    void montar() {
        servico = new SecaoServiceImpl(secoes, produtos, new Acesso(),
                Validation.buildDefaultValidatorFactory().getValidator());
        when(secoes.saveAndFlush(any(Secao.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(produtos.buscarComCategoria(anyCollection())).thenAnswer(chamada -> catalogo.stream()
                .filter(produto -> chamada.<List<Long>>getArgument(0).contains(produto.getId())).toList());
    }

    @AfterEach
    void limpar() {
        sair();
    }

    @Test
    void inclusaoGeraOSlugDoTituloEGravaOsProdutosNaOrdemDaLista() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        Categoria camisetas = categoria("Camisetas");
        Produto primeiro = noCatalogo(camisetas);
        Produto segundo = noCatalogo(camisetas);
        Produto terceiro = noCatalogo(camisetas);
        SecaoForm form = form("  Promoções de Verão ", TipoSecao.PRODUTOS);
        form.setProdutos(List.of(terceiro.getId(), primeiro.getId(), segundo.getId()));

        servico.incluir(form);

        Secao gravada = gravada();
        assertThat(gravada.getTitulo()).isEqualTo("Promoções de Verão");
        assertThat(gravada.getSlug()).isEqualTo("promocoes-de-verao");
        assertThat(gravada.getTipo()).isEqualTo(TipoSecao.PRODUTOS);
        assertThat(gravada.getItens()).extracting(item -> item.getProduto().getId())
                .containsExactly(terceiro.getId(), primeiro.getId(), segundo.getId());
        assertThat(gravada.getItens()).extracting(SecaoProduto::getOrdem).containsExactly(1, 2, 3);
    }

    @Test
    void slugRepetidoOuTituloSemLetrasSaoRecusados() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        when(secoes.existsBySlug("novidades")).thenReturn(true);

        assertThatThrownBy(() -> servico.incluir(form("Novidades!", TipoSecao.PRODUTOS)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("\"novidades\"");
        assertThatThrownBy(() -> servico.incluir(form("***", TipoSecao.PRODUTOS)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("letra ou número");
        verify(secoes, never()).saveAndFlush(any(Secao.class));
    }

    @Test
    void segundaSecaoDeEstilosOuAvaliacoesERecusadaMasDeProdutosNao() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        when(secoes.existsByTipo(any(TipoSecao.class))).thenReturn(true);

        assertThatThrownBy(() -> servico.incluir(form("Outros estilos", TipoSecao.ESTILOS)))
                .isInstanceOf(NegocioException.class)
                .hasMessage("Já existe uma seção do tipo Estilos. A página inicial mostra só uma; altere a que existe.");
        assertThatThrownBy(() -> servico.incluir(form("Outras avaliações", TipoSecao.AVALIACOES)))
                .isInstanceOf(NegocioException.class).hasMessageContaining("tipo Avaliações");
        verify(secoes, never()).saveAndFlush(any(Secao.class));

        servico.incluir(form("Lançamentos", TipoSecao.PRODUTOS));
        assertThat(gravada().getTipo()).isEqualTo(TipoSecao.PRODUTOS);
    }

    @Test
    void secaoQueNaoEDeProdutosNaoAceitaProdutos() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        Produto camiseta = noCatalogo(categoria("Camisetas"));
        SecaoForm form = form("Estilos", TipoSecao.ESTILOS);
        form.setProdutos(List.of(camiseta.getId()));

        assertThatThrownBy(() -> servico.incluir(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Só seções do tipo Produtos");
        verify(secoes, never()).saveAndFlush(any(Secao.class));
    }

    @Test
    void alteracaoNuncaMudaSlugNemTipo() {
        entrarCom(CodigoPermissao.SECAO_ALTERAR);
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        SecaoForm form = servico.paraAlterar(existente.getId());
        form.setTitulo("Novidades da semana");
        form.setTipo(TipoSecao.ESTILOS);
        form.setOrdem(7);
        form.setAtiva(false);

        servico.alterar(form);

        assertThat(existente.getTitulo()).isEqualTo("Novidades da semana");
        assertThat(existente.getSlug()).isEqualTo("novidades");
        assertThat(existente.getTipo()).isEqualTo(TipoSecao.PRODUTOS);
        assertThat(existente.getOrdem()).isEqualTo(7);
        assertThat(existente.isAtiva()).isFalse();
        verify(secoes, never()).existsBySlug(anyString());
        verify(secoes, never()).existsByTipo(any(TipoSecao.class));
        verify(secoes).flush();
    }

    @Test
    void reordenarReaproveitaOsItensERetiraOsQueSairam() {
        entrarCom(CodigoPermissao.SECAO_ALTERAR);
        Categoria camisetas = categoria("Camisetas");
        Produto a = noCatalogo(camisetas);
        Produto b = noCatalogo(camisetas);
        Produto c = noCatalogo(camisetas);
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        existente.trocarProdutos(List.of(a, b, c));
        SecaoProduto itemDeA = existente.getItens().getFirst();
        SecaoForm form = servico.paraAlterar(existente.getId());
        form.setProdutos(List.of(c.getId(), a.getId()));

        servico.alterar(form);

        assertThat(existente.getItens()).extracting(item -> item.getProduto().getId())
                .containsExactly(c.getId(), a.getId());
        assertThat(existente.getItens()).extracting(SecaoProduto::getOrdem).containsExactly(1, 2);
        assertThat(existente.getItens().get(1)).isSameAs(itemDeA);
    }

    @Test
    void produtoInativoNaoEntraMasOQueJaEstaNaSecaoContinua() {
        entrarCom(CodigoPermissao.SECAO_ALTERAR);
        Categoria camisetas = categoria("Camisetas");
        Produto jaNaSecao = noCatalogo(camisetas);
        Produto inativo = noCatalogo(camisetas);
        inativo.setAtivo(false);
        Categoria inativa = categoria("Bonés");
        inativa.setAtivo(false);
        Produto deCategoriaInativa = noCatalogo(inativa);
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        existente.trocarProdutos(List.of(jaNaSecao));
        jaNaSecao.setAtivo(false);

        SecaoForm comInativo = servico.paraAlterar(existente.getId());
        comInativo.setProdutos(List.of(jaNaSecao.getId(), inativo.getId()));
        assertThatThrownBy(() -> servico.alterar(comInativo)).isInstanceOf(NegocioException.class)
                .hasMessageContaining(inativo.getNome());
        SecaoForm comCategoriaInativa = servico.paraAlterar(existente.getId());
        comCategoriaInativa.setProdutos(List.of(deCategoriaInativa.getId()));
        assertThatThrownBy(() -> servico.alterar(comCategoriaInativa)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("categoria inativa");
        assertThat(existente.getItens()).extracting(SecaoProduto::getProduto).containsExactly(jaNaSecao);

        SecaoForm soOQueJaEstava = servico.paraAlterar(existente.getId());
        soOQueJaEstava.setTitulo("Novidades de novo");
        soOQueJaEstava.setProdutos(List.of(jaNaSecao.getId()));
        servico.alterar(soOQueJaEstava);
        assertThat(existente.getTitulo()).isEqualTo("Novidades de novo");
        assertThat(existente.getItens()).extracting(SecaoProduto::getProduto).containsExactly(jaNaSecao);
    }

    @Test
    void produtoRepetidoOuQueNaoExisteMaisERecusado() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        Produto camiseta = noCatalogo(categoria("Camisetas"));
        SecaoForm repetido = form("Novidades", TipoSecao.PRODUTOS);
        repetido.setProdutos(List.of(camiseta.getId(), camiseta.getId()));
        SecaoForm sumiu = form("Novidades", TipoSecao.PRODUTOS);
        sumiu.setProdutos(List.of(camiseta.getId(), 999_999L));

        assertThatThrownBy(() -> servico.incluir(repetido)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("mais de uma vez");
        assertThatThrownBy(() -> servico.incluir(sumiu)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("não existe mais");
        verify(secoes, never()).saveAndFlush(any(Secao.class));
    }

    @Test
    void validacaoDoTituloEDaOrdem() {
        entrarCom(CodigoPermissao.SECAO_INCLUIR);
        for (String invalido : List.of(" ", "x".repeat(121), "a\u0000b")) {
            assertThatThrownBy(() -> servico.incluir(form(invalido, TipoSecao.PRODUTOS)))
                    .isInstanceOf(NegocioException.class);
        }
        SecaoForm ordemZero = form("Novidades", TipoSecao.PRODUTOS);
        ordemZero.setOrdem(0);
        SecaoForm semOrdem = form("Novidades", TipoSecao.PRODUTOS);
        semOrdem.setOrdem(null);

        assertThatThrownBy(() -> servico.incluir(ordemZero)).isInstanceOf(NegocioException.class)
                .hasMessage("A ordem deve ser 1 ou mais");
        assertThatThrownBy(() -> servico.incluir(semOrdem)).isInstanceOf(NegocioException.class)
                .hasMessage("Informe a ordem");
        verify(secoes, never()).saveAndFlush(any(Secao.class));
    }

    @Test
    void conflitoDeVersaoNaoAlteraNada() {
        entrarCom(CodigoPermissao.SECAO_ALTERAR);
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        SecaoForm form = servico.paraAlterar(existente.getId());
        naVersao(existente, 1L);
        form.setTitulo("Mudada depois");

        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessage("Esta seção foi alterada por outra pessoa. Abra-a de novo para continuar.");
        assertThat(existente.getTitulo()).isEqualTo("Novidades");
        verify(secoes, never()).flush();
    }

    @Test
    void excluirRetiraOsProdutosAntesDeApagarASecao() {
        entrarCom(CodigoPermissao.SECAO_EXCLUIR);
        Categoria camisetas = categoria("Camisetas");
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        existente.trocarProdutos(List.of(noCatalogo(camisetas), noCatalogo(camisetas)));

        servico.excluir(existente.getId());

        assertThat(existente.getItens()).isEmpty();
        InOrder ordem = inOrder(secoes);
        ordem.verify(secoes).flush();
        ordem.verify(secoes).delete(existente);
        ordem.verify(secoes).flush();
        verify(produtos, never()).delete(any(Produto.class));
    }

    @Test
    void cadaAcaoExigeASuaPermissaoNoServidor() {
        entrarCom(CodigoPermissao.SECAO_VISUALIZAR);
        Secao existente = cadastrada("Novidades", TipoSecao.PRODUTOS);
        SecaoForm alteracao = form("Outra", TipoSecao.PRODUTOS);
        alteracao.setId(existente.getId());
        alteracao.setVersao(existente.getVersao());

        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.produtosParaEscolha(null)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(form("Nova", TipoSecao.PRODUTOS)))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.produtosParaEscolha(existente.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        verify(secoes, never()).saveAndFlush(any(Secao.class));
        verify(secoes, never()).delete(any(Secao.class));
        assertThat(existente.getTitulo()).isEqualTo("Novidades");

        entrarCom(CodigoPermissao.CATEGORIA_VISUALIZAR);
        assertThatThrownBy(() -> servico.buscaPaginada(new SecaoFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(existente.getId())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void listagemTrazAQuantidadeDeProdutosDeCadaSecao() {
        entrarCom(CodigoPermissao.SECAO_VISUALIZAR);
        Secao novidades = cadastrada("Novidades", TipoSecao.PRODUTOS);
        Secao estilos = cadastrada("Estilos", TipoSecao.ESTILOS);
        when(secoes.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(novidades, estilos)));
        when(secoes.contarProdutos(List.of(novidades.getId(), estilos.getId())))
                .thenReturn(List.of(new QuantidadeDeProdutosDTO(novidades.getId(), 4L)));

        List<SecaoListaDTO> lista = servico.buscaPaginada(new SecaoFiltroDTO()).getContent();

        assertThat(lista).extracting(SecaoListaDTO::getQuantidadeDeProdutos).containsExactly(4L, 0L);
        assertThat(lista).extracting(SecaoListaDTO::isDeProdutos).containsExactly(true, false);
    }

    private Produto noCatalogo(Categoria categoria) {
        Produto produto = produto(categoria);
        catalogo.add(produto);
        return produto;
    }

    private Secao cadastrada(String titulo, TipoSecao tipo) {
        Secao secao = secao(titulo, tipo);
        when(secoes.findById(secao.getId())).thenReturn(Optional.of(secao));
        when(secoes.buscarComItens(secao.getId())).thenReturn(Optional.of(secao));
        return secao;
    }

    private Secao gravada() {
        ArgumentCaptor<Secao> gravada = ArgumentCaptor.forClass(Secao.class);
        verify(secoes, atLeastOnce()).saveAndFlush(gravada.capture());
        return gravada.getValue();
    }

    private static SecaoForm form(String titulo, TipoSecao tipo) {
        SecaoForm form = new SecaoForm();
        form.setTitulo(titulo);
        form.setTipo(tipo);
        form.setOrdem(5);
        return form;
    }

    private static void entrarCom(CodigoPermissao... codigos) {
        comoUsuario(usuario(perfil(codigos)));
    }
}
