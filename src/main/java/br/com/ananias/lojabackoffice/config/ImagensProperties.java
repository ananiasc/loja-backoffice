package br.com.ananias.lojabackoffice.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@Getter
@Setter
@Validated
@ConfigurationProperties("loja-bo.imagens")
public class ImagensProperties {

    @NotNull
    private URI endpoint;

    @NotBlank
    private String bucket;

    @NotBlank
    private String chaveAcesso;

    @NotBlank
    private String chaveSecreta;
}
