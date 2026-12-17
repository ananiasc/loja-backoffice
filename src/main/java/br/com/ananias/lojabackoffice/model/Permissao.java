package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

@Entity
@Immutable
@Table(name = "permissao")
@Audited(withModifiedFlag = true)
@AuditTable(value = "permissao_aud", schema = "auditoria_backoffice")
public class Permissao {

    @Id
    private Long id;

    @Column(nullable = false, length = 60)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_permissao_pai")
    private Permissao pai;

    @Column(nullable = false)
    private Integer ordem;

    protected Permissao() {
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public Permissao getPai() {
        return pai;
    }

    public Integer getOrdem() {
        return ordem;
    }
}
