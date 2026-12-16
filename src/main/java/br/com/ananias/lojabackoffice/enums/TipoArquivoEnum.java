package br.com.ananias.lojabackoffice.enums;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

public enum TipoArquivoEnum {

    AVIF("image/avif", "avif"),
    WEBP("image/webp", "webp"),
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg");

    public static final int TAMANHO_MAXIMO_IMAGEM = 5 * 1024 * 1024;

    public static final Set<TipoArquivoEnum> IMAGENS_DE_PRODUTO = EnumSet.of(AVIF, WEBP, PNG, JPEG);

    private static final byte[] ASSINATURA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private static final byte[] ASSINATURA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private static final byte[] ASSINATURA_RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);

    private static final byte[] MARCA_WEBP = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private static final byte[] CAIXA_FTYP = "ftyp".getBytes(StandardCharsets.US_ASCII);

    private static final Set<String> MARCAS_AVIF = Set.of("avif", "avis");

    private static final int INICIO_DA_MARCA = 8;

    private static final int FIM_DA_MARCA = 12;

    private final String contentType;

    private final String extensao;

    TipoArquivoEnum(String contentType, String extensao) {
        this.contentType = contentType;
        this.extensao = extensao;
    }

    public String getContentType() {
        return contentType;
    }

    public String getExtensao() {
        return extensao;
    }

    public static Optional<TipoArquivoEnum> detectar(byte[] conteudo) {
        if (conteudo == null || conteudo.length < FIM_DA_MARCA) {
            return Optional.empty();
        }
        if (trecho(conteudo, 0, ASSINATURA_PNG)) {
            return Optional.of(PNG);
        }
        if (trecho(conteudo, 0, ASSINATURA_JPEG)) {
            return Optional.of(JPEG);
        }
        if (ehWebp(conteudo)) {
            return Optional.of(WEBP);
        }
        if (ehAvif(conteudo)) {
            return Optional.of(AVIF);
        }
        return Optional.empty();
    }

    public static String contentTypeDe(byte[] conteudo) {
        return detectar(conteudo).map(TipoArquivoEnum::getContentType).orElse("application/octet-stream");
    }

    private static boolean ehWebp(byte[] conteudo) {
        return trecho(conteudo, 0, ASSINATURA_RIFF)
                && trecho(conteudo, INICIO_DA_MARCA, MARCA_WEBP);
    }

    private static boolean ehAvif(byte[] conteudo) {
        if (!trecho(conteudo, 4, CAIXA_FTYP)) {
            return false;
        }
        String marca = new String(conteudo, INICIO_DA_MARCA, FIM_DA_MARCA - INICIO_DA_MARCA,
                StandardCharsets.US_ASCII);
        return MARCAS_AVIF.contains(marca);
    }

    private static boolean trecho(byte[] conteudo, int inicio, byte[] esperado) {
        return Arrays.equals(conteudo, inicio, inicio + esperado.length, esperado, 0, esperado.length);
    }
}
