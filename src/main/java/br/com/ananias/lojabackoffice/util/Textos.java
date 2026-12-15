package br.com.ananias.lojabackoffice.util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Textos {

    private static final Pattern CONTROLE = Pattern.compile("\\p{Cntrl}");
    private static final Pattern LOGIN = Pattern.compile("[a-z0-9._@-]{3,60}");
    private static final int LIMITE_NO_LOG = 80;

    public static final int BYTES_MAXIMOS_DA_SENHA = 72;

    private Textos() {
    }

    public static String paraLog(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = CONTROLE.matcher(texto).replaceAll("_");
        return limpo.length() > LIMITE_NO_LOG ? limpo.substring(0, LIMITE_NO_LOG) + "…" : limpo;
    }

    public static boolean temControle(String texto) {
        return texto != null && CONTROLE.matcher(texto).find();
    }

    public static String normalizarLogin(String login) {
        return login == null ? "" : login.strip().toLowerCase(Locale.ROOT);
    }

    public static boolean loginValido(String loginNormalizado) {
        return loginNormalizado != null && LOGIN.matcher(loginNormalizado).matches();
    }

    public static boolean senhaCabe(String senha) {
        return senha != null && senha.getBytes(StandardCharsets.UTF_8).length <= BYTES_MAXIMOS_DA_SENHA;
    }

    public static String aparar(String texto) {
        return texto == null ? null : texto.strip();
    }
}
