package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;

import java.util.Set;

public interface ArquivoService {

    ArquivoHigienizado higienizar(byte[] conteudo, Set<TipoArquivoEnum> permitidos);
}
