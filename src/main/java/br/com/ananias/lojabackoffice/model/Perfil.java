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

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "perfil")
@Audited(withModifiedFlag = true)
@AuditTable(value = "perfil_aud", schema = "auditoria_backoffice")
public class Perfil extends Auditado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nome;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(nullable = false)
    private boolean administrador;

    @ManyToMany
    @AuditJoinTable(name = "perfil_permissao_aud", schema = "auditoria_backoffice")
    @JoinTable(name = "perfil_permissao",
            joinColumns = @JoinColumn(name = "id_perfil"),
            inverseJoinColumns = @JoinColumn(name = "id_permissao"))
    private Set<Permissao> permissoes = new HashSet<>();

    public Long getId() {
        return id;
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

    public boolean isAdministrador() {
        return administrador;
    }

    public void setAdministrador(boolean administrador) {
        this.administrador = administrador;
    }

    public Set<Permissao> getPermissoes() {
        return permissoes;
    }

    public void trocarPermissoes(Set<Permissao> novas) {
        permissoes.clear();
        permissoes.addAll(novas);
    }

    public Set<String> codigos() {
        return permissoes.stream().map(Permissao::getCodigo).collect(Collectors.toSet());
    }
}
