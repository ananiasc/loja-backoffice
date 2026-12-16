package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "cliente", schema = "public")
public class Cliente {

    @Id
    @Column(insertable = false, updatable = false)
    private Long id;

    @Column(nullable = false, length = 120, insertable = false, updatable = false)
    private String nome;

    @Column(nullable = false, length = 254, insertable = false, updatable = false)
    private String email;

    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    private Instant criadoEm;

    @Column(nullable = false, insertable = false)
    private boolean ativo = true;

    @Column(name = "motivo_bloqueio", length = 500, insertable = false)
    private String motivoBloqueio;

    @Column(name = "data_bloqueio", insertable = false)
    private Instant dataBloqueio;

    @Column(name = "usuario_bloqueio", insertable = false)
    private Long usuarioBloqueio;

    protected Cliente() {
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public String getMotivoBloqueio() {
        return motivoBloqueio;
    }

    public Instant getDataBloqueio() {
        return dataBloqueio;
    }

    public Long getUsuarioBloqueio() {
        return usuarioBloqueio;
    }

    public void bloquear(String motivo, Long operador) {
        this.ativo = false;
        this.motivoBloqueio = motivo;
        this.dataBloqueio = Instant.now();
        this.usuarioBloqueio = operador;
    }

    public void desbloquear() {
        this.ativo = true;
        this.motivoBloqueio = null;
        this.dataBloqueio = null;
        this.usuarioBloqueio = null;
    }
}
