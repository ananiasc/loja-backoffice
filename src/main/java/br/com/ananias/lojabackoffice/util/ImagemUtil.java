package br.com.ananias.lojabackoffice.util;

import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;

import java.security.SecureRandom;
import java.util.regex.Pattern;

public final class ImagemUtil {

    public static final Pattern NOME_VALIDO = Pattern.compile("[a-z0-9-]{1,200}\\.[a-z0-9]{1,10}");

    private static final String CARACTERES_DO_SUFIXO = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final int TAMANHO_DO_SUFIXO = 8;
    private static final SecureRandom SORTEIO = new SecureRandom();

    private ImagemUtil() {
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
}
