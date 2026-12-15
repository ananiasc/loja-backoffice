package br.com.ananias.lojabackoffice.specifications;

public enum MatchMode {
    START, END, ANYWHERE, EXACT;

    public String toPattern(String value) {
        String escapado = escapar(value);
        return switch (this) {
            case START -> escapado + "%";
            case END -> "%" + escapado;
            case ANYWHERE -> "%" + escapado + "%";
            case EXACT -> escapado;
        };
    }

    private static String escapar(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
