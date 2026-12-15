package br.com.ananias.lojabackoffice.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Getter
@Setter
public class Produto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    @NotBlank(message = "Informe o nome")
    @Size(max = 80, message = "O nome deve ter até 80 caracteres")
    private String nome;

    @NotNull(message = "Informe o preço")
    @Positive(message = "O preço deve ser maior que zero")
    private BigDecimal preco;

    @NotNull(message = "Informe a quantidade")
    @PositiveOrZero(message = "A quantidade não pode ser negativa")
    private Integer quantidade;

    public Produto copiar() {
        Produto copia = new Produto();
        copia.setId(id);
        copia.setNome(nome);
        copia.setPreco(preco);
        copia.setQuantidade(quantidade);
        return copia;
    }
}
