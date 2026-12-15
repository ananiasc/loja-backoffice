package br.com.ananias.lojabackoffice.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class EstoqueBaixoFiltroDTO extends BaseLazyFiltroDTO {

    @Serial
    private static final long serialVersionUID = 1L;
}
