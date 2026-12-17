package br.com.ananias.lojabackoffice.util;

import java.util.List;

public final class TemaUtil {

    public static final List<String> TEMAS = List.of(
            "aura-light-emerald",
            "aura-dark-emerald",
            "saga-blue",
            "arya-blue",
            "vela-blue",
            "bootstrap4-blue-light",
            "bootstrap4-blue-dark",
            "bootstrap4-purple-light",
            "bootstrap4-purple-dark",
            "material-indigo-light",
            "material-indigo-dark",
            "material-deeppurple-light",
            "material-deeppurple-dark",
            "material-compact-indigo-light",
            "material-compact-indigo-dark",
            "material-compact-deeppurple-light",
            "material-compact-deeppurple-dark",
            "nova-light",
            "nova-dark",
            "nova-colored",
            "luna-amber",
            "luna-blue",
            "luna-green",
            "luna-pink");

    public static final String TEMA_PADRAO = TEMAS.getFirst();

    private TemaUtil() {
    }

    public static String temaOuPadrao(String tema) {
        if (tema != null && TEMAS.contains(tema)) {
            return tema;
        }
        return TEMA_PADRAO;
    }
}
