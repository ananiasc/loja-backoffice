package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.model.Secao;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

@Getter
public class SecaoListaDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final Integer ordem;
    private final String titulo;
    private final String slug;
    private final TipoSecao tipo;
    private final boolean ativa;
    private final long quantidadeDeProdutos;

    public SecaoListaDTO(Secao secao, long quantidadeDeProdutos) {
        this.id = secao.getId();
        this.ordem = secao.getOrdem();
        this.titulo = secao.getTitulo();
        this.slug = secao.getSlug();
        this.tipo = secao.getTipo();
        this.ativa = secao.isAtiva();
        this.quantidadeDeProdutos = quantidadeDeProdutos;
    }

    public boolean isDeProdutos() {
        return tipo.isProdutos();
    }
}
