package br.com.ananias.lojabackoffice.dto;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Getter
public class GrupoDePermissoes implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String nome;
    private final List<ItemDePermissao> itens;
    private List<String> selecionados = new ArrayList<>();

    public GrupoDePermissoes(String nome, List<ItemDePermissao> itens) {
        this.nome = nome;
        this.itens = List.copyOf(itens);
    }

    public void setSelecionados(List<String> selecionados) {
        this.selecionados = new ArrayList<>();
        if (selecionados != null) {
            this.selecionados.addAll(selecionados);
        }
    }
}
