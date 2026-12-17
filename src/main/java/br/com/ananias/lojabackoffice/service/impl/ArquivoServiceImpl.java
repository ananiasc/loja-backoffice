package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ArquivoHigienizado;
import br.com.ananias.lojabackoffice.enums.TipoArquivoEnum;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.service.ArquivoService;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ArquivoServiceImpl implements ArquivoService {

    @Override
    public ArquivoHigienizado higienizar(byte[] conteudo, Set<TipoArquivoEnum> permitidos) {
        if (conteudo == null || conteudo.length == 0) {
            throw new NegocioException("Escolha um arquivo de imagem.");
        }
        if (conteudo.length > TipoArquivoEnum.TAMANHO_MAXIMO_IMAGEM) {
            throw new NegocioException("A imagem passa do tamanho máximo de 5 MB.");
        }
        TipoArquivoEnum tipo = TipoArquivoEnum.detectar(conteudo)
                .filter(permitidos::contains)
                .orElseThrow(() -> new NegocioException("Tipo de arquivo não permitido. Envie uma imagem "
                        + descrever(permitidos) + "."));
        return new ArquivoHigienizado(tipo, conteudo);
    }

    private static String descrever(Set<TipoArquivoEnum> permitidos) {
        return permitidos.stream().map(Enum::name).sorted().collect(Collectors.joining(", "));
    }
}
