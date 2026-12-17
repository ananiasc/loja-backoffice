package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.time.Instant;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Entity
@Table(name = "usuario")
@Audited(withModifiedFlag = true)
@AuditTable(value = "usuario_aud", schema = "auditoria_backoffice")
public class Usuario extends Auditado {

    private static final Pattern FORMATO_DO_LOGIN = Pattern.compile("[a-z0-9._@-]{3,60}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60, updatable = false)
    private String login;

    @Column(nullable = false, length = 120)
    private String nome;

    @NotAudited
    @Column(nullable = false, length = 100)
    private String senha;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "data_alteracao_senha")
    private Instant dataAlteracaoSenha;

    @Column(length = 60)
    private String tema;

    @ManyToMany
    @AuditJoinTable(name = "usuario_perfil_aud", schema = "auditoria_backoffice")
    @JoinTable(name = "usuario_perfil",
            joinColumns = @JoinColumn(name = "id_usuario"),
            inverseJoinColumns = @JoinColumn(name = "id_perfil"))
    private Set<Perfil> perfis = new HashSet<>();

    protected Usuario() {
    }

    public Usuario(String login, String nome) {
        this.login = login;
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getTema() {
        return tema;
    }

    public void setTema(String tema) {
        this.tema = tema;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSenha() {
        return senha;
    }

    public void trocarSenha(String hash) {
        this.senha = hash;
        this.dataAlteracaoSenha = Instant.now();
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public Instant getDataAlteracaoSenha() {
        return dataAlteracaoSenha;
    }

    public Set<Perfil> getPerfis() {
        return perfis;
    }

    public void trocarPerfis(Set<Perfil> novos) {
        perfis.clear();
        perfis.addAll(novos);
    }

    public static String normalizarLogin(String login) {
        if (login == null) {
            return "";
        }
        return login.strip().toLowerCase(Locale.ROOT);
    }

    public static boolean loginValido(String loginNormalizado) {
        return loginNormalizado != null && FORMATO_DO_LOGIN.matcher(loginNormalizado).matches();
    }
}
