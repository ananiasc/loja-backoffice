package br.com.ananias.lojabackoffice.model;

import br.com.ananias.lojabackoffice.listener.RevisaoListener;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "revinfo", schema = "auditoria_backoffice")
@RevisionEntity(RevisaoListener.class)
public class Revisao {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "revinfo_seq")
    @SequenceGenerator(name = "revinfo_seq", sequenceName = "revinfo_seq", schema = "auditoria_backoffice",
            allocationSize = 1)
    @RevisionNumber
    @Column(name = "rev")
    private Integer numero;

    @RevisionTimestamp
    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Column(length = 60)
    private String login;

    public Integer getNumero() {
        return numero;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Revisao revisao && numero != null && Objects.equals(numero, revisao.numero);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(numero);
    }
}
