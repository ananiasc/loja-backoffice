package br.com.ananias.lojabackoffice.listener;

import br.com.ananias.lojabackoffice.config.ImagensProperties;
import br.com.ananias.lojabackoffice.event.ImagemDoProdutoTrocada;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.service.ImagemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ImagemDoProdutoListenerTest {

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private S3Client s3;

    private ImagemDoProdutoListener listener;

    @BeforeEach
    void montar() {
        ImagensProperties propriedades = new ImagensProperties();
        propriedades.setEndpoint(URI.create("http://armazenamento:9000"));
        propriedades.setBucket("loja-imagens");
        propriedades.setChaveAcesso("acesso");
        propriedades.setChaveSecreta("secreta");
        listener = new ImagemDoProdutoListener(produtos, new ImagemService(s3, propriedades));
    }

    @Test
    void depoisDoCommitApagaAAntigaENuncaANova() {
        listener.aoCommit(new ImagemDoProdutoTrocada("camisa-nova-abcd1234.png", "camisa.avif"));

        assertThat(apagado()).isEqualTo("camisa.avif");
        verify(produtos).existsByImagemUrlEndingWith("/camisa.avif");
    }

    @Test
    void depoisDoCommitSemImagemAntigaNaoTocaNoBucket() {
        listener.aoCommit(new ImagemDoProdutoTrocada("camisa-nova-abcd1234.png", null));

        verifyNoInteractions(s3);
    }

    @Test
    void noRollbackApagaANovaEMantemAAntiga() {
        listener.aoRollback(new ImagemDoProdutoTrocada("camisa-nova-abcd1234.png", "camisa.avif"));

        assertThat(apagado()).isEqualTo("camisa-nova-abcd1234.png");
        verify(produtos, never()).existsByImagemUrlEndingWith(any());
    }

    @Test
    void noRollbackDaExclusaoNaoApagaNada() {
        listener.aoRollback(new ImagemDoProdutoTrocada(null, "camisa.avif"));

        verifyNoInteractions(s3);
    }

    @Test
    void naoApagaArquivoQueOutroProdutoUsa() {
        when(produtos.existsByImagemUrlEndingWith("/compartilhada.avif")).thenReturn(true);

        listener.aoCommit(new ImagemDoProdutoTrocada(null, "compartilhada.avif"));

        verifyNoInteractions(s3);
    }

    @Test
    void naoApagaNomeForaDoPadrao() {
        listener.aoCommit(new ImagemDoProdutoTrocada(null, "../outro-bucket/arquivo.png"));
        listener.aoRollback(new ImagemDoProdutoTrocada("Maiuscula.PNG", null));

        verifyNoInteractions(s3);
    }

    @Test
    void falhaDoArmazenamentoSoRegistra() {
        when(s3.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(S3Exception.builder().message("fora do ar").build());

        assertThatCode(() -> listener.aoCommit(new ImagemDoProdutoTrocada(null, "camisa.avif")))
                .doesNotThrowAnyException();
        assertThatCode(() -> listener.aoRollback(new ImagemDoProdutoTrocada("camisa-nova-abcd1234.png", null)))
                .doesNotThrowAnyException();
    }

    private String apagado() {
        ArgumentCaptor<DeleteObjectRequest> requisicao = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(requisicao.capture());
        assertThat(requisicao.getValue().bucket()).isEqualTo("loja-imagens");
        return requisicao.getValue().key();
    }
}
