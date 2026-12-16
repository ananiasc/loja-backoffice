package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class ProdutoForm implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long versao;

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "O nome deve ter até 120 caracteres")
    @Pattern(regexp = "\\P{Cc}*", message = "O nome não pode ter caracteres de controle")
    private String nome;

    @NotBlank(message = "Informe a descrição")
    @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres")
    private String descricao;

    @NotNull(message = "Informe a categoria")
    private Long categoriaId;

    @NotNull(message = "Informe o preço")
    @Positive(message = "O preço deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Preço inválido")
    private BigDecimal preco;

    @Positive(message = "O preço original deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Preço original inválido")
    private BigDecimal precoOriginal;

    @NotNull(message = "Informe o estoque")
    @PositiveOrZero(message = "O estoque não pode ser negativo")
    private Integer estoque;

    private boolean ativo = true;

    private String nomeDaImagem;

    private ArquivoHigienizado imagemNova;

    public boolean isInclusao() {
        return id == null;
    }
}
