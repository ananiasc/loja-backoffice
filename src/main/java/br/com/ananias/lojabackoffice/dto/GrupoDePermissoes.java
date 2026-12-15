package br.com.ananias.lojabackoffice.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class GrupoDePermissoes implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String nome;
    private final List<Item> itens;
    private List<String> selecionados = new ArrayList<>();

    public GrupoDePermissoes(String nome, List<Item> itens) {
        this.nome = nome;
        this.itens = List.copyOf(itens);
    }

    public String getNome() {
        return nome;
    }

    public List<Item> getItens() {
        return itens;
    }

    public List<String> getSelecionados() {
        return selecionados;
    }

    public void setSelecionados(List<String> selecionados) {
        this.selecionados = selecionados == null ? new ArrayList<>() : new ArrayList<>(selecionados);
    }

    public record Item(String codigo, String nome) implements Serializable {

        public String getCodigo() {
            return codigo;
        }

        public String getNome() {
            return nome;
        }
    }
}
