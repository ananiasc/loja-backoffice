package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TrocaDeSenhaForm {

    @NotBlank(message = "Informe a senha atual")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String atual;

    @NotBlank(message = "Informe a nova senha")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String nova;

    @NotBlank(message = "Confirme a nova senha")
    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String confirmacao;
}
