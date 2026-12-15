package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Perfil;
import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Date;

public class PerfilResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String nome;
    private final boolean ativo;
    private final boolean administrador;
    private final int quantidadeDePermissoes;
    private final boolean gerivel;
    private final Instant dataInclusao;
    private final Instant dataAlteracao;

    public PerfilResumo(Perfil perfil, boolean gerivel) {
        this.id = perfil.getId();
        this.nome = perfil.getNome();
        this.ativo = perfil.isAtivo();
        this.administrador = perfil.isAdministrador();
        this.quantidadeDePermissoes = perfil.getPermissoes().size();
        this.gerivel = gerivel;
        this.dataInclusao = perfil.getDataInclusao();
        this.dataAlteracao = perfil.getDataAlteracao();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public boolean isAdministrador() {
        return administrador;
    }

    public int getQuantidadeDePermissoes() {
        return quantidadeDePermissoes;
    }

    public boolean isGerivel() {
        return gerivel;
    }

    public Date getDataInclusao() {
        return dataInclusao == null ? null : Date.from(dataInclusao);
    }

    public Date getDataAlteracao() {
        return dataAlteracao == null ? null : Date.from(dataAlteracao);
    }
}
