package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class EstiloForm implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long versao;

    @NotBlank(message = "Informe o nome")
    @Size(max = 80, message = "O nome deve ter até 80 caracteres")
    @Pattern(regexp = "\\P{Cc}*", message = "O nome não pode ter caracteres de controle")
    private String nome;

    @NotNull(message = "Informe a ordem")
    @Min(value = 1, message = "A ordem deve ser 1 ou mais")
    @Max(value = 9999, message = "A ordem deve ser até 9999")
    private Integer ordem;

    private boolean ativo = true;

    private String nomeDaImagem;

    private ArquivoHigienizado imagemNova;

    public boolean isInclusao() {
        return id == null;
    }
}
