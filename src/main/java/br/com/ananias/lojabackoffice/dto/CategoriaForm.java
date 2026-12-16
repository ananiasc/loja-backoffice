package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
public class CategoriaForm implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long versao;

    @NotBlank(message = "Informe o nome")
    @Size(max = 80, message = "O nome deve ter até 80 caracteres")
    @Pattern(regexp = "\\P{Cc}*", message = "O nome não pode ter caracteres de controle")
    private String nome;

    private boolean ativo = true;

    public boolean isInclusao() {
        return id == null;
    }
}
