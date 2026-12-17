package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "estilo", schema = "public")
@Audited(withModifiedFlag = true)
@AuditTable(value = "estilo_aud", schema = "auditoria")
public class Estilo extends Auditado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe o nome")
    @Size(max = 80, message = "O nome deve ter até 80 caracteres")
    @Column(nullable = false, length = 80)
    private String nome;

    @NotBlank(message = "Informe o slug")
    @Size(max = 80, message = "O slug deve ter até 80 caracteres")
    @Column(nullable = false, length = 80, updatable = false)
    private String slug;

    @Size(max = 500)
    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    @NotNull(message = "Informe a ordem")
    @Min(value = 1, message = "A ordem deve ser 1 ou mais")
    @Max(value = 9999, message = "A ordem deve ser até 9999")
    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false)
    private boolean ativo = true;

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
