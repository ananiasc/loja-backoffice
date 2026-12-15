package br.com.ananias.lojabackoffice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class UsuarioForm implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long versao;

    @NotBlank(message = "Informe o login")
    @Pattern(regexp = "[A-Za-z0-9._@-]{3,60}",
            message = "O login deve ter de 3 a 60 caracteres: letras sem acento, números, ponto, hífen, sublinhado ou @")
    private String login;

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "O nome deve ter até 120 caracteres")
    @Pattern(regexp = "\\P{Cc}*", message = "O nome não pode ter caracteres de controle")
    private String nome;

    private boolean ativo = true;

    private List<Long> perfis = new ArrayList<>();

    @Size(max = 72, message = "A senha deve ter no máximo 72 caracteres")
    private String senha;

    @Size(max = 72, message = "A confirmação deve ter no máximo 72 caracteres")
    private String confirmacao;

    public boolean isInclusao() {
        return id == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public List<Long> getPerfis() {
        return perfis;
    }

    public void setPerfis(List<Long> perfis) {
        this.perfis = new ArrayList<>();
        if (perfis != null) {
            this.perfis.addAll(perfis);
        }
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getConfirmacao() {
        return confirmacao;
    }

    public void setConfirmacao(String confirmacao) {
        this.confirmacao = confirmacao;
    }
}
