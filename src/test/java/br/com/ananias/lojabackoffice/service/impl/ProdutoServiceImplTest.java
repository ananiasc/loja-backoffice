package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.config.ImagensProperties;
import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.dto.EstoqueBaixoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.ProdutoForm;
import br.com.ananias.lojabackoffice.dto.ProdutoListaDTO;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.event.ImagemTrocada;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.repository.CategoriaRepository;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.util.ImagemUtil;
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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProdutoServiceImplTest {

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private CategoriaRepository categorias;

    @Mock
    private S3Client s3;

    @Mock
    private ApplicationEventPublisher eventos;

    private final Categoria camisetas = categoria("Camisetas");
    private final Categoria bermudas = categoria("Bermudas");
    private ProdutoServiceImpl servico;

    @BeforeEach
    void montar() {
        ImagensProperties propriedades = new ImagensProperties();
        propriedades.setEndpoint(URI.create("http://armazenamento:9000/"));
        propriedades.setBucket("loja-imagens");
        propriedades.setChaveAcesso("acesso");
        propriedades.setChaveSecreta("secreta");
        servico = new ProdutoServiceImpl(produtos, categorias, new Acesso(),
                Validation.buildDefaultValidatorFactory().getValidator(), new ArquivoServiceImpl(),
                new ImagemServiceImpl(s3, propriedades), eventos);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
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
    void categoriaInativaERecusadaNaInclusaoENaAlteracao() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR, CodigoPermissao.PRODUTO_ALTERAR);
        bermudas.setAtivo(false);
        ProdutoForm inclusao = formValido();
        inclusao.setCategoriaId(bermudas.getId());

        assertThatThrownBy(() -> servico.incluir(inclusao)).isInstanceOf(NegocioException.class)
                .hasMessage("Categoria inativa. Escolha outra.");
        verify(produtos, never()).saveAndFlush(any(Produto.class));

        Produto naInativa = cadastrado(bermudas);
        ProdutoForm semTrocar = servico.paraAlterar(naInativa.getId());
        semTrocar.setNome("Outro nome");
        assertThatThrownBy(() -> servico.alterar(semTrocar)).isInstanceOf(NegocioException.class)
                .hasMessage("Categoria inativa. Escolha outra.");
        verify(produtos, never()).flush();

        ProdutoForm trocando = servico.paraAlterar(naInativa.getId());
        trocando.setCategoriaId(camisetas.getId());
        servico.alterar(trocando);
        assertThat(naInativa.getCategoria()).isSameAs(camisetas);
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
        when(produtos.secoesDoProduto(emSecao.getId())).thenReturn(Optional.of("Novidades"));
        when(produtos.secoesDoProduto(livre.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servico.excluir(emSecao.getId())).isInstanceOf(NegocioException.class)
                .hasMessage("Este produto está na seção Novidades. Retire-o da seção ou inative-o.");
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
        assertThatThrownBy(() -> servico.categoriasDoFiltro()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.categoriasAtivas()).isInstanceOf(AccessDeniedException.class);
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

    @Test
    void tipoDeImagemEDetectadoPeloConteudoENaoPeloNome() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        List<byte[]> recusados = List.of(
                "GIF89a-imagem-animada".getBytes(StandardCharsets.US_ASCII),
                "<svg xmlns=\"http://www.w3.org/2000/svg\"><script/></svg>".getBytes(StandardCharsets.UTF_8),
                "texto qualquer renomeado para foto.png".getBytes(StandardCharsets.UTF_8),
                new byte[0]);

        for (byte[] conteudo : recusados) {
            ProdutoForm form = formValido();
            assertThatThrownBy(() -> servico.anexarImagem(form, conteudo)).isInstanceOf(NegocioException.class);
            assertThat(form.getImagemNova()).isNull();
        }

        assertThat(tipoAnexado(png())).isEqualTo(TipoArquivoEnum.PNG);
        assertThat(tipoAnexado(jpeg())).isEqualTo(TipoArquivoEnum.JPEG);
        assertThat(tipoAnexado(webp())).isEqualTo(TipoArquivoEnum.WEBP);
        assertThat(tipoAnexado(avif())).isEqualTo(TipoArquivoEnum.AVIF);
        verifyNoInteractions(s3);
    }

    @Test
    void imagemAcimaDeCincoMegaEhRecusada() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm form = formValido();
        byte[] noLimite = Arrays.copyOf(png(), TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM);
        byte[] acima = Arrays.copyOf(png(), TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM + 1);

        assertThatThrownBy(() -> servico.anexarImagem(form, acima)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("5 MB");
        assertThat(form.getImagemNova()).isNull();

        servico.anexarImagem(form, noLimite);
        assertThat(form.getImagemNova().conteudo()).hasSize(TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM);
    }

    @Test
    void imagemSoVaiAoArmazenamentoAoSalvarComNomeNovoNoPadraoDoBackend() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm form = formValido();
        form.setNome("  Camisa Ação & Ñandu / 2026  ");
        servico.anexarImagem(form, png());
        verifyNoInteractions(s3);

        servico.incluir(form);
        ProdutoForm outro = formValido();
        outro.setNome("Camisa Ação & Ñandu / 2026");
        servico.anexarImagem(outro, avif());
        servico.incluir(outro);

        ArgumentCaptor<PutObjectRequest> enviados = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3, times(2)).putObject(enviados.capture(), any(RequestBody.class));
        PutObjectRequest primeiro = enviados.getAllValues().get(0);
        PutObjectRequest segundo = enviados.getAllValues().get(1);
        assertThat(primeiro.bucket()).isEqualTo("loja-imagens");
        assertThat(primeiro.key()).matches("camisa-acao-nandu-2026-[a-z0-9]{8}\\.png")
                .matches(ImagemUtil.NOME_VALIDO);
        assertThat(primeiro.contentType()).isEqualTo("image/png");
        assertThat(segundo.key()).matches("camisa-acao-nandu-2026-[a-z0-9]{8}\\.avif")
                .isNotEqualTo(primeiro.key());
        assertThat(segundo.contentType()).isEqualTo("image/avif");

        ArgumentCaptor<Produto> gravados = ArgumentCaptor.forClass(Produto.class);
        verify(produtos, times(2)).saveAndFlush(gravados.capture());
        assertThat(gravados.getAllValues().get(0).getImagemUrl())
                .isEqualTo("http://armazenamento:9000/loja-imagens/" + primeiro.key());
    }

    @Test
    void alteracaoTrocaAImagemSemReaproveitarONomeAntigo() {
        entrarCom(CodigoPermissao.PRODUTO_ALTERAR);
        Produto existente = cadastrado(camisetas);
        existente.setImagemUrl("http://armazenamento:9000/loja-imagens/camiseta.avif");
        ProdutoForm form = servico.paraAlterar(existente.getId());
        assertThat(form.getNomeDaImagem()).isEqualTo("camiseta.avif");

        servico.alterar(form);
        verifyNoInteractions(s3);
        assertThat(existente.getImagemUrl()).endsWith("/camiseta.avif");

        servico.anexarImagem(form, webp());
        servico.alterar(form);

        ArgumentCaptor<PutObjectRequest> enviado = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(enviado.capture(), any(RequestBody.class));
        assertThat(enviado.getValue().key()).endsWith(".webp").isNotEqualTo("camiseta.avif");
        assertThat(existente.getImagemUrl()).endsWith("/" + enviado.getValue().key());
    }

    @Test
    void falhaDoArmazenamentoNaoSalvaOProduto() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR, CodigoPermissao.PRODUTO_ALTERAR);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("fora do ar").build());
        ProdutoForm inclusao = formValido();
        servico.anexarImagem(inclusao, png());

        assertThatThrownBy(() -> servico.incluir(inclusao)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Nada foi salvo");
        verify(produtos, never()).saveAndFlush(any(Produto.class));

        Produto existente = cadastrado(camisetas);
        ProdutoForm alteracao = servico.paraAlterar(existente.getId());
        servico.anexarImagem(alteracao, png());

        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(NegocioException.class);
        assertThat(existente.getImagemUrl()).isNull();
        verify(produtos, never()).flush();
    }

    @Test
    void semPermissaoDeGravarNaoAnexaNemEnvia() {
        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR, CodigoPermissao.PRODUTO_INCLUIR);
        Produto existente = cadastrado(camisetas);
        ProdutoForm alteracao = formValido();
        alteracao.setId(existente.getId());
        alteracao.setVersao(existente.getVersao());

        assertThatThrownBy(() -> servico.anexarImagem(alteracao, png())).isInstanceOf(AccessDeniedException.class);
        alteracao.setImagemNova(new ArquivoHigienizado(TipoArquivoEnum.PNG, png()));
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(AccessDeniedException.class);

        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR, CodigoPermissao.PRODUTO_ALTERAR);
        ProdutoForm inclusao = formValido();
        assertThatThrownBy(() -> servico.anexarImagem(inclusao, png())).isInstanceOf(AccessDeniedException.class);
        inclusao.setImagemNova(new ArquivoHigienizado(TipoArquivoEnum.PNG, png()));
        assertThatThrownBy(() -> servico.incluir(inclusao)).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(s3);
        verify(produtos, never()).saveAndFlush(any(Produto.class));
        assertThat(existente.getImagemUrl()).isNull();
    }

    @Test
    void inclusaoComImagemPublicaSoONomeNovo() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        ProdutoForm semImagem = formValido();
        servico.incluir(semImagem);
        verify(eventos, never()).publishEvent(any(Object.class));

        ProdutoForm comImagem = formValido();
        servico.anexarImagem(comImagem, png());
        servico.incluir(comImagem);

        String nome = enviado().key();
        verify(eventos).publishEvent(new ImagemTrocada(nome, null));
    }

    @Test
    void alteracaoSoPublicaQuandoTrocaAImagemELevaONomeAntigo() {
        entrarCom(CodigoPermissao.PRODUTO_ALTERAR);
        Produto existente = cadastrado(camisetas);
        existente.setImagemUrl("http://armazenamento:9000/loja-imagens/camiseta.avif");

        servico.alterar(servico.paraAlterar(existente.getId()));
        verify(eventos, never()).publishEvent(any(Object.class));

        ProdutoForm troca = servico.paraAlterar(existente.getId());
        servico.anexarImagem(troca, webp());
        servico.alterar(troca);

        String nome = enviado().key();
        verify(eventos).publishEvent(new ImagemTrocada(nome, "camiseta.avif"));
    }

    @Test
    void exclusaoPublicaAImagemDoProdutoParaApagarDepoisDoCommit() {
        entrarCom(CodigoPermissao.PRODUTO_EXCLUIR);
        Produto semImagem = cadastrado(camisetas);
        servico.excluir(semImagem.getId());
        verify(eventos, never()).publishEvent(any(Object.class));

        Produto comImagem = cadastrado(camisetas);
        comImagem.setImagemUrl("http://armazenamento:9000/loja-imagens/bermuda.png");
        servico.excluir(comImagem.getId());

        verify(eventos).publishEvent(new ImagemTrocada(null, "bermuda.png"));
    }

    @Test
    void falhaNoEnvioNaoPublicaEvento() {
        entrarCom(CodigoPermissao.PRODUTO_INCLUIR);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("fora do ar").build());
        ProdutoForm form = formValido();
        servico.anexarImagem(form, png());

        assertThatThrownBy(() -> servico.incluir(form)).isInstanceOf(NegocioException.class);
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    private PutObjectRequest enviado() {
        ArgumentCaptor<PutObjectRequest> enviado = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(enviado.capture(), any(RequestBody.class));
        return enviado.getValue();
    }

    private TipoArquivoEnum tipoAnexado(byte[] conteudo) {
        ProdutoForm form = formValido();
        servico.anexarImagem(form, conteudo);
        return form.getImagemNova().tipo();
    }

    private static byte[] png() {
        return comCauda(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
    }

    private static byte[] jpeg() {
        return comCauda(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
    }

    private static byte[] webp() {
        return comCauda("RIFF\u0000\u0000\u0000\u0000WEBPVP8 ".getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] avif() {
        return comCauda("\u0000\u0000\u0000\u001cftypavif".getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] comCauda(byte[] inicio) {
        return Arrays.copyOf(inicio, inicio.length + 32);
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
