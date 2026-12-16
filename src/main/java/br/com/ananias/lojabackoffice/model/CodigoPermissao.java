package br.com.ananias.lojabackoffice.model;

import br.com.ananias.lojabackoffice.security.SegurancaConst;

public enum CodigoPermissao {

    INICIO_VISUALIZAR,
    APARENCIA_ALTERAR,
    PRODUTO_VISUALIZAR,
    PRODUTO_INCLUIR,
    PRODUTO_ALTERAR,
    PRODUTO_EXCLUIR,
    CATEGORIA_VISUALIZAR,
    CATEGORIA_INCLUIR,
    CATEGORIA_ALTERAR,
    CATEGORIA_EXCLUIR,
    SECAO_VISUALIZAR,
    SECAO_INCLUIR,
    SECAO_ALTERAR,
    SECAO_EXCLUIR,
    ESTILO_VISUALIZAR,
    ESTILO_INCLUIR,
    ESTILO_ALTERAR,
    ESTILO_EXCLUIR,
    CLIENTE_VISUALIZAR,
    CLIENTE_BLOQUEAR,
    USUARIO_VISUALIZAR,
    USUARIO_INCLUIR,
    USUARIO_ALTERAR,
    USUARIO_EXCLUIR,
    PERFIL_VISUALIZAR,
    PERFIL_INCLUIR,
    PERFIL_ALTERAR,
    PERFIL_EXCLUIR,
    SESSAO_VISUALIZAR,
    SESSAO_ENCERRAR,
    MONITORAMENTO_VISUALIZAR;

    public String getAutoridade() {
        return SegurancaConst.PREFIXO_PAPEL + name();
    }

    public static String autoridadeDe(String codigo) {
        return SegurancaConst.PREFIXO_PAPEL + codigo;
    }
}
