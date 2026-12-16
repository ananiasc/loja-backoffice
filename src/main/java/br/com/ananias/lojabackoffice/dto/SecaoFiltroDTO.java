package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class SecaoFiltroDTO extends BaseLazyFiltroDTO {

    @Serial
    private static final long serialVersionUID = 1L;

    @Size(max = 120, message = "Filtro inválido.")
    @Pattern(regexp = "[^\\p{Cntrl}]*", message = "Filtro inválido.")
    private String titulo;
    private TipoSecao tipo;
    private String situacao = "ATIVOS";

    public Boolean getAtiva() {
        if ("ATIVOS".equals(situacao)) {
            return Boolean.TRUE;
        }
        if ("INATIVOS".equals(situacao)) {
            return Boolean.FALSE;
        }
        return null;
    }
}
