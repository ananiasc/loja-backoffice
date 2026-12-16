package br.com.ananias.lojabackoffice.enums;

public enum TipoSecao {

    PRODUTOS("Produtos"),
    ESTILOS("Estilos"),
    AVALIACOES("Avaliações");

    private final String descricao;

    TipoSecao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    public boolean isProdutos() {
        return this == PRODUTOS;
    }
}
