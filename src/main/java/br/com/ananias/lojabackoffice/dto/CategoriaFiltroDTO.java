package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class CategoriaFiltroDTO extends BaseLazyFiltroDTO {

    @Serial
    private static final long serialVersionUID = 1L;

    @Size(max = 80, message = "Filtro inválido.")
    @Pattern(regexp = "[^\\p{Cntrl}]*", message = "Filtro inválido.")
    private String nome;
    private String situacao = "ATIVOS";

    public Boolean getAtivo() {
        if ("ATIVOS".equals(situacao)) {
            return Boolean.TRUE;
        }
        if ("INATIVOS".equals(situacao)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
