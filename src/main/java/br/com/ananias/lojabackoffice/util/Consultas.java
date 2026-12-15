package br.com.ananias.lojabackoffice.util;

import java.util.Locale;

public final class Consultas {

    private Consultas() {
    }

    public static String padraoContendo(String texto) {
        String escapado = texto.strip().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escapado + "%";
    }

    public static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
