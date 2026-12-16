package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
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
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class SecaoForm implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long versao;

    @NotBlank(message = "Informe o título")
    @Size(max = 120, message = "O título deve ter até 120 caracteres")
    @Pattern(regexp = "\\P{Cc}*", message = "O título não pode ter caracteres de controle")
    private String titulo;

    @NotNull(message = "Informe o tipo")
    private TipoSecao tipo = TipoSecao.PRODUTOS;

    @NotNull(message = "Informe a ordem")
    @Min(value = 1, message = "A ordem deve ser 1 ou mais")
    @Max(value = 9999, message = "A ordem deve ser até 9999")
    private Integer ordem;

    private boolean ativa = true;

    private List<Long> produtos = new ArrayList<>();

    public boolean isInclusao() {
        return id == null;
    }

    public boolean isDeProdutos() {
        return tipo != null && tipo.isProdutos();
    }
}
