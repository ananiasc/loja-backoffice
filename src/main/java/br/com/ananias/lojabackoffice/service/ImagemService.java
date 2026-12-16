package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.config.ImagensProperties;
import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Service
public class ImagemService {

    public static final Pattern NOME_VALIDO = Pattern.compile("[a-z0-9-]{1,200}\\.[a-z0-9]{1,10}");

    private static final String CARACTERES_DO_SUFIXO = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int TAMANHO_DO_SUFIXO = 8;
    private static final SecureRandom SORTEIO = new SecureRandom();

    private final S3Client s3;
    private final String bucket;
    private final String endereco;

    public ImagemService(S3Client s3, ImagensProperties propriedades) {
        this.s3 = s3;
        this.bucket = propriedades.getBucket();
        this.endereco = propriedades.getEndpoint().toString().replaceAll("/+$", "") + "/" + bucket + "/";
    }

    public static String nomeDe(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        return url.substring(url.lastIndexOf('/') + 1);
    }

    public static String nomeNovo(String base, TipoArquivoEnum tipo) {
        StringBuilder nome = new StringBuilder(base).append('-');
        for (int posicao = 0; posicao < TAMANHO_DO_SUFIXO; posicao++) {
            nome.append(CARACTERES_DO_SUFIXO.charAt(SORTEIO.nextInt(CARACTERES_DO_SUFIXO.length())));
        }
        return nome.append('.').append(tipo.getExtensao()).toString();
    }

    public String enviar(String nome, ArquivoHigienizado arquivo) {
        if (!NOME_VALIDO.matcher(nome).matches()) {
            throw new NegocioException("Nome de imagem inválido.");
        }
        PutObjectRequest requisicao = PutObjectRequest.builder()
                .bucket(bucket)
                .key(nome)
                .contentType(arquivo.tipo().getContentType())
                .contentLength((long) arquivo.conteudo().length)
                .build();
        try {
            s3.putObject(requisicao, RequestBody.fromBytes(arquivo.conteudo()));
            return endereco + nome;
        } catch (SdkException erro) {
            log.warn("Falha ao enviar a imagem {} ao armazenamento: {}", nome, erro.getMessage());
            throw new NegocioException("Não foi possível enviar a imagem. Nada foi salvo; tente de novo.");
        }
    }

    public void apagar(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            log.warn("Imagem {} não apagada: nome fora do padrão.", nome);
            return;
        }
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(nome).build());
        log.info("Imagem {} apagada do armazenamento.", nome);
    }

    public Optional<byte[]> buscar(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            return Optional.empty();
        }
        GetObjectRequest requisicao = GetObjectRequest.builder().bucket(bucket).key(nome).build();
        try {
            return s3.getObject(requisicao, (resposta, corpo) -> ler(nome, resposta, corpo));
        } catch (SdkException erro) {
            log.warn("Falha ao buscar a imagem {} no armazenamento: {}", nome, erro.getMessage());
            return Optional.empty();
        }
    }

    private static Optional<byte[]> ler(String nome, GetObjectResponse resposta, AbortableInputStream corpo)
            throws IOException {
        if (resposta.contentLength() != null && resposta.contentLength() > TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM) {
            return recusarPeloTamanho(nome, corpo);
        }
        byte[] conteudo = corpo.readNBytes(TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM + 1);
        if (conteudo.length > TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM) {
            return recusarPeloTamanho(nome, corpo);
        }
        return Optional.of(conteudo);
    }

    private static Optional<byte[]> recusarPeloTamanho(String nome, AbortableInputStream corpo) {
        log.warn("Imagem {} recusada: maior que {} bytes", nome, TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM);
        corpo.abort();
        return Optional.empty();
    }
}
