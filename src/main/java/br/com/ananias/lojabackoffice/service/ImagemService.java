package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;

import java.util.Optional;

public interface ImagemService {

    String enviar(String nome, ArquivoHigienizado arquivo);

    void apagar(String nome);

    Optional<byte[]> buscar(String nome);
}
