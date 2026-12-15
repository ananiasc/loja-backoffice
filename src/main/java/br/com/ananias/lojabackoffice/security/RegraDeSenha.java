package br.com.ananias.lojabackoffice.security;

import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.util.Textos;

public final class RegraDeSenha {

    public static final int TAMANHO_MINIMO = 8;
    public static final String DESCRICAO =
            "A senha deve ter ao menos 8 caracteres, com letra e número, e no máximo 72 bytes.";

    private RegraDeSenha() {
    }

    public static boolean atende(String senha) {
        return senha != null
                && senha.codePointCount(0, senha.length()) >= TAMANHO_MINIMO
                && Textos.senhaCabe(senha)
                && !Textos.temControle(senha)
                && senha.codePoints().anyMatch(Character::isLetter)
                && senha.codePoints().anyMatch(Character::isDigit);
    }

    public static void conferir(String senha) {
        if (!atende(senha)) {
            throw new NegocioException(DESCRICAO);
        }
    }

    public static void conferir(String senha, String confirmacao) {
        conferir(senha);
        if (!senha.equals(confirmacao)) {
            throw new NegocioException("A confirmação não é igual à senha.");
        }
    }
}
