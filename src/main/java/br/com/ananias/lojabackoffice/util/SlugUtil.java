package br.com.ananias.lojabackoffice.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SlugUtil {

    public static final int TAMANHO_MAXIMO_DO_SLUG = 80;

    private SlugUtil() {
    }

    public static String slugLimitado(String texto) {
        String slug = slug(texto);
        if (slug.length() > TAMANHO_MAXIMO_DO_SLUG) {
            return slug.substring(0, TAMANHO_MAXIMO_DO_SLUG).replaceAll("-+$", "");
        }
        return slug;
    }

    public static String slug(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
    }
}
