package br.com.ananias.lojabackoffice.dto;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.util.Datas;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class UsuarioResumo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String login;
    private final String nome;
    private final boolean ativo;
    private final List<String> perfis;
    private final Instant dataInclusao;
    private final Instant dataAlteracao;
    private final Instant dataAlteracaoSenha;

    public UsuarioResumo(Usuario usuario) {
        this.id = usuario.getId();
        this.login = usuario.getLogin();
        this.nome = usuario.getNome();
        this.ativo = usuario.isAtivo();
        this.perfis = usuario.getPerfis().stream().map(Perfil::getNome)
                .sorted(Comparator.comparing(String::toLowerCase)).toList();
        this.dataInclusao = usuario.getDataInclusao();
        this.dataAlteracao = usuario.getDataAlteracao();
        this.dataAlteracaoSenha = usuario.getDataAlteracaoSenha();
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public List<String> getPerfis() {
        return perfis;
    }


    public Date getDataInclusao() {
        return Datas.paraDate(dataInclusao);
    }

    public Date getDataAlteracao() {
        return Datas.paraDate(dataAlteracao);
    }

    public Date getDataAlteracaoSenha() {
        return Datas.paraDate(dataAlteracaoSenha);
    }
}
