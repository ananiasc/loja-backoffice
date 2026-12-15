package br.com.ananias.lojabackoffice.security;

import java.time.Duration;

public final class SegurancaConst {

    public static final int CUSTO_BCRYPT = 12;
    public static final int CUSTO_BCRYPT_MINIMO = 4;

    public static final int CONFERENCIAS_SIMULTANEAS = 4;
    public static final Duration ESPERA_POR_VAGA = Duration.ofMillis(800);

    public static final int FALHAS_POR_LOGIN_E_IP = 5;
    public static final int FALHAS_POR_IP = 30;
    public static final Duration JANELA_DE_FALHAS = Duration.ofMinutes(15);
    public static final int MAXIMO_DE_ENTRADAS = 10_000;

    public static final int FALHAS_NA_TROCA_DE_SENHA = 5;
    public static final Duration BLOQUEIO_DA_TROCA_DE_SENHA = Duration.ofMinutes(15);

    public static final String MENSAGEM_FALHA = "Usuário ou senha inválidos.";
    public static final String MENSAGEM_MUITAS_TENTATIVAS =
            "Muitas tentativas sem sucesso. Aguarde alguns minutos e tente de novo.";
    public static final String MENSAGEM_OCUPADO = "Serviço ocupado. Tente de novo em instantes.";
    public static final String MENSAGEM_TROCA_BLOQUEADA =
            "Muitas tentativas com a senha atual incorreta. Aguarde alguns minutos para tentar de novo.";

    public static final String AUTORIDADE_ADMINISTRADOR = "ADMINISTRADOR";
    public static final String PREFIXO_PAPEL = "ROLE_";

    public static final String URL_LOGIN = "/login.xhtml";
    public static final String URL_LOGOUT = "/logout";
    public static final String URL_ACESSO_NEGADO = "/acessoNegado.xhtml";
    public static final String URL_ERRO = "/paginaDeErro.xhtml";
    public static final String PARAMETRO_USUARIO = "usuario";
    public static final String PARAMETRO_SENHA = "senha";
    public static final String ATRIBUTO_ULTIMO_LOGIN = "LOJA_BO_ULTIMO_LOGIN";

    private SegurancaConst() {
    }
}
