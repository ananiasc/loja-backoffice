package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class ClienteFiltroDTO extends BaseLazyFiltroDTO {

    @Serial
    private static final long serialVersionUID = 1L;

    @Size(max = 120, message = "Filtro inválido.")
    @Pattern(regexp = "[^\\p{Cntrl}]*", message = "Filtro inválido.")
    private String nome;

    @Size(max = 254, message = "Filtro inválido.")
    @Pattern(regexp = "[^\\p{Cntrl}]*", message = "Filtro inválido.")
    private String email;

    private String situacao = "TODOS";

    public Boolean getAtivo() {
        if ("ATIVOS".equals(situacao)) {
            return Boolean.TRUE;
        }
        if ("BLOQUEADOS".equals(situacao)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
