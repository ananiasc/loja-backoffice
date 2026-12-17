package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@MappedSuperclass
@Audited(withModifiedFlag = true)
@EntityListeners(AuditingEntityListener.class)
public abstract class Auditado {

    @Version
    @Column(name = "versao", nullable = false)
    private Long versao;

    @CreatedDate
    @Column(name = "data_inclusao", nullable = false, updatable = false)
    private Instant dataInclusao;

    @CreatedBy
    @Column(name = "usuario_inclusao", updatable = false)
    private Long usuarioInclusao;

    @LastModifiedDate
    @Column(name = "data_alteracao")
    private Instant dataAlteracao;

    @LastModifiedBy
    @Column(name = "usuario_alteracao")
    private Long usuarioAlteracao;

    public Long getVersao() {
        return versao;
    }

    public Instant getDataInclusao() {
        return dataInclusao;
    }

    public Long getUsuarioInclusao() {
        return usuarioInclusao;
    }

    public Instant getDataAlteracao() {
        return dataAlteracao;
    }

    public Long getUsuarioAlteracao() {
        return usuarioAlteracao;
    }
}
