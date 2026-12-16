package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;

import java.io.Serializable;

public record ArquivoHigienizado(TipoArquivoEnum tipo, byte[] conteudo) implements Serializable {
}
