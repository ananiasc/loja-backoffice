package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.config.ImagensProperties;
import br.com.ananias.lojabackoffice.dto.EstiloFiltroDTO;
import br.com.ananias.lojabackoffice.dto.EstiloForm;
import br.com.ananias.lojabackoffice.event.ImagemTrocada;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Estilo;
import br.com.ananias.lojabackoffice.repository.EstiloRepository;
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
import org.springframework.security.access.AccessDeniedException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.comoUsuario;
import static br.com.ananias.lojabackoffice.support.EntidadesEmMemoria.estilo;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EstiloServiceImplTest {

    private static final String ENDERECO = "http://armazenamento:9000/loja-imagens/";

    @Mock
    private EstiloRepository estilos;

    @Mock
    private S3Client s3;

    @Mock
    private ApplicationEventPublisher eventos;

    private EstiloServiceImpl servico;

    @BeforeEach
    void montar() {
        ImagensProperties propriedades = new ImagensProperties();
        propriedades.setEndpoint(URI.create("http://armazenamento:9000/"));
        propriedades.setBucket("loja-imagens");
        propriedades.setChaveAcesso("acesso");
        propriedades.setChaveSecreta("secreta");
        servico = new EstiloServiceImpl(estilos, new Acesso(), Validation.buildDefaultValidatorFactory().getValidator(),
                new ArquivoServiceImpl(), new ImagemServiceImpl(s3, propriedades), eventos);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
        when(estilos.saveAndFlush(any(Estilo.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @AfterEach
    void limpar() {
        sair();
    }

    @Test
    void inclusaoGeraOSlugDoNomeSemAcentoEComHifens() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        EstiloForm form = form("  Praia & Verão ");
        form.setAtivo(false);

        servico.incluir(form);

        Estilo gravado = gravado();
        assertThat(gravado.getNome()).isEqualTo("Praia & Verão");
        assertThat(gravado.getSlug()).isEqualTo("praia-verao");
        assertThat(gravado.getOrdem()).isEqualTo(5);
        assertThat(gravado.isAtivo()).isFalse();
        assertThat(gravado.getImagemUrl()).isNull();
    }

    @Test
    void slugRepetidoOuNomeSemLetrasSaoRecusados() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        when(estilos.existsBySlug("casual")).thenReturn(true);

        assertThatThrownBy(() -> servico.incluir(form("Casual!"))).isInstanceOf(NegocioException.class)
                .hasMessageContaining("\"casual\"");
        assertThatThrownBy(() -> servico.incluir(form("&&&"))).isInstanceOf(NegocioException.class)
                .hasMessageContaining("letra ou número");
        verify(estilos, never()).saveAndFlush(any(Estilo.class));
    }

    @Test
    void nomeRepetidoSemDiferenciarMaiusculasERecusado() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR, CodigoPermissao.ESTILO_ALTERAR);
        when(estilos.existeNome(eq("CASUAL"), any())).thenReturn(true);
        Estilo existente = cadastrado("Social");

        assertThatThrownBy(() -> servico.incluir(form("CASUAL"))).isInstanceOf(NegocioException.class)
                .hasMessage("Já existe um estilo com este nome.");
        EstiloForm alteracao = servico.paraAlterar(existente.getId());
        alteracao.setNome("CASUAL");
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(NegocioException.class)
                .hasMessage("Já existe um estilo com este nome.");
        verify(estilos).existeNome("CASUAL", existente.getId());
        assertThat(existente.getNome()).isEqualTo("Social");
    }

    @Test
    void validacaoDoNomeEDaOrdem() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        for (String invalido : List.of(" ", "x".repeat(81), "a\u0000b")) {
            assertThatThrownBy(() -> servico.incluir(form(invalido))).isInstanceOf(NegocioException.class);
        }
        for (Integer invalida : Arrays.asList(null, 0, 10000)) {
            EstiloForm form = form("Casual");
            form.setOrdem(invalida);
            assertThatThrownBy(() -> servico.incluir(form)).isInstanceOf(NegocioException.class)
                    .hasMessageContaining("ordem");
        }
        verify(estilos, never()).saveAndFlush(any(Estilo.class));
    }

    @Test
    void alteracaoMudaNomeOrdemESituacaoMasNuncaOSlug() {
        entrarCom(CodigoPermissao.ESTILO_ALTERAR);
        Estilo existente = cadastrado("Casual");
        EstiloForm form = servico.paraAlterar(existente.getId());
        form.setNome("Casual de fim de semana");
        form.setOrdem(9);
        form.setAtivo(false);

        servico.alterar(form);

        assertThat(existente.getNome()).isEqualTo("Casual de fim de semana");
        assertThat(existente.getSlug()).isEqualTo("casual");
        assertThat(existente.getOrdem()).isEqualTo(9);
        assertThat(existente.isAtivo()).isFalse();
        verify(estilos, never()).existsBySlug(anyString());
        verify(estilos).flush();
    }

    @Test
    void imagemAnexadaSoVaiAoArmazenamentoAoSalvarComONomeDoSlug() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        EstiloForm form = form("Praia");

        servico.anexarImagem(form, png());
        verifyNoInteractions(s3);
        servico.incluir(form);

        PutObjectRequest enviado = enviado();
        assertThat(enviado.key()).matches("praia-[a-z0-9]{8}\\.png").matches(ImagemUtil.NOME_VALIDO);
        assertThat(enviado.bucket()).isEqualTo("loja-imagens");
        assertThat(gravado().getImagemUrl()).isEqualTo(ENDERECO + enviado.key());
        verify(eventos).publishEvent(new ImagemTrocada(enviado.key(), null));
    }

    @Test
    void arquivoQueNaoEImagemERecusadoNoAnexo() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        EstiloForm form = form("Praia");

        assertThatThrownBy(() -> servico.anexarImagem(form, "não sou imagem".getBytes()))
                .isInstanceOf(NegocioException.class).hasMessageContaining("Tipo de arquivo não permitido");
        assertThat(form.getImagemNova()).isNull();
    }

    @Test
    void trocaDeImagemPublicaANovaEAAntigaESemTrocaNaoPublica() {
        entrarCom(CodigoPermissao.ESTILO_ALTERAR);
        Estilo existente = cadastrado("Casual");
        existente.setImagemUrl(ENDERECO + "casual.avif");

        servico.alterar(servico.paraAlterar(existente.getId()));
        verify(eventos, never()).publishEvent(any(Object.class));

        EstiloForm troca = servico.paraAlterar(existente.getId());
        servico.anexarImagem(troca, png());
        servico.alterar(troca);

        String nome = enviado().key();
        assertThat(nome).startsWith("casual-");
        assertThat(existente.getImagemUrl()).isEqualTo(ENDERECO + nome);
        verify(eventos).publishEvent(new ImagemTrocada(nome, "casual.avif"));
    }

    @Test
    void falhaNoEnvioNaoGravaNemPublica() {
        entrarCom(CodigoPermissao.ESTILO_INCLUIR);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("fora do ar").build());
        EstiloForm form = form("Praia");
        servico.anexarImagem(form, png());

        assertThatThrownBy(() -> servico.incluir(form)).isInstanceOf(NegocioException.class)
                .hasMessageContaining("Nada foi salvo");
        verify(estilos, never()).saveAndFlush(any(Estilo.class));
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    @Test
    void exclusaoPublicaAImagemParaApagarDepoisDoCommit() {
        entrarCom(CodigoPermissao.ESTILO_EXCLUIR);
        Estilo semImagem = cadastrado("Festa");
        servico.excluir(semImagem.getId());
        verify(estilos).delete(semImagem);
        verify(eventos, never()).publishEvent(any(Object.class));

        Estilo comImagem = cadastrado("Academia");
        comImagem.setImagemUrl(ENDERECO + "gym.avif");
        servico.excluir(comImagem.getId());

        verify(estilos).delete(comImagem);
        verify(eventos).publishEvent(new ImagemTrocada(null, "gym.avif"));
    }

    @Test
    void conflitoDeVersaoNaoAlteraNemEnviaImagem() {
        entrarCom(CodigoPermissao.ESTILO_ALTERAR);
        Estilo existente = cadastrado("Casual");
        EstiloForm form = servico.paraAlterar(existente.getId());
        servico.anexarImagem(form, png());
        naVersao(existente, 1L);
        form.setNome("Mudado depois");

        assertThatThrownBy(() -> servico.alterar(form)).isInstanceOf(NegocioException.class)
                .hasMessage("Este estilo foi alterado por outra pessoa. Abra-o de novo para continuar.");
        assertThat(existente.getNome()).isEqualTo("Casual");
        verifyNoInteractions(s3);
        verify(estilos, never()).flush();
    }

    @Test
    void cadaAcaoExigeASuaPermissaoNoServidor() {
        entrarCom(CodigoPermissao.ESTILO_VISUALIZAR);
        Estilo existente = cadastrado("Casual");
        EstiloForm inclusao = form("Novo");
        EstiloForm alteracao = form("Outro");
        alteracao.setId(existente.getId());
        alteracao.setVersao(existente.getVersao());

        assertThatThrownBy(() -> servico.paraIncluir()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.anexarImagem(inclusao, png())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.incluir(inclusao)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.paraAlterar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.anexarImagem(alteracao, png())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.alterar(alteracao)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        verify(estilos, never()).saveAndFlush(any(Estilo.class));
        verify(estilos, never()).delete(any(Estilo.class));
        verifyNoInteractions(s3, eventos);

        entrarCom(CodigoPermissao.PRODUTO_VISUALIZAR);
        assertThatThrownBy(() -> servico.buscaPaginada(new EstiloFiltroDTO()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.detalhar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> servico.imagem("casual.avif")).isInstanceOf(AccessDeniedException.class);
    }

    private Estilo cadastrado(String nome) {
        Estilo estilo = estilo(nome);
        when(estilos.findById(estilo.getId())).thenReturn(Optional.of(estilo));
        return estilo;
    }

    private Estilo gravado() {
        ArgumentCaptor<Estilo> gravado = ArgumentCaptor.forClass(Estilo.class);
        verify(estilos, atLeastOnce()).saveAndFlush(gravado.capture());
        return gravado.getValue();
    }

    private PutObjectRequest enviado() {
        ArgumentCaptor<PutObjectRequest> enviado = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(enviado.capture(), any(RequestBody.class));
        return enviado.getValue();
    }

    private static byte[] png() {
        byte[] conteudo = Arrays.copyOf(new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}, 64);
        Arrays.fill(conteudo, 8, 64, (byte) 7);
        return conteudo;
    }

    private static EstiloForm form(String nome) {
        EstiloForm form = new EstiloForm();
        form.setNome(nome);
        form.setOrdem(5);
        return form;
    }

    private static void entrarCom(CodigoPermissao... codigos) {
        comoUsuario(usuario(perfil(codigos)));
    }
}
