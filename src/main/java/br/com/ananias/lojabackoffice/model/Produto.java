package br.com.ananias.lojabackoffice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Entity
@Table(name = "produto", schema = "public")
@Audited(withModifiedFlag = true)
@AuditTable(value = "produto_aud", schema = "auditoria")
public class Produto extends Auditado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe o nome")
    @Size(max = 120, message = "O nome deve ter até 120 caracteres")
    @Column(nullable = false, length = 120)
    private String nome;

    @NotBlank(message = "Informe a descrição")
    @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres")
    @Column(nullable = false, length = 2000)
    private String descricao;

    @NotNull(message = "Informe o preço")
    @Positive(message = "O preço deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Preço inválido")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Positive(message = "O preço original deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "Preço original inválido")
    @Column(name = "preco_original", precision = 12, scale = 2)
    private BigDecimal precoOriginal;

    @NotNull(message = "Informe o estoque")
    @PositiveOrZero(message = "O estoque não pode ser negativo")
    @Column(nullable = false)
    private Integer estoque;

    @Size(max = 500)
    @Column(name = "imagem_url", length = 500)
    private String imagemUrl;

    @Column(nullable = false)
    private boolean ativo = true;

    @NotNull(message = "Informe a categoria")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @DecimalMin("0")
    @DecimalMax("5")
    @Column(nullable = false, precision = 2, scale = 1, updatable = false)
    private BigDecimal nota = BigDecimal.ZERO;

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public BigDecimal getPrecoOriginal() {
        return precoOriginal;
    }

    public void setPrecoOriginal(BigDecimal precoOriginal) {
        this.precoOriginal = precoOriginal;
    }

    public Integer getEstoque() {
        return estoque;
    }

    public void setEstoque(Integer estoque) {
        this.estoque = estoque;
    }

    public String getImagemUrl() {
        return imagemUrl;
    }

    public void setImagemUrl(String imagemUrl) {
        this.imagemUrl = imagemUrl;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public BigDecimal getNota() {
        return nota;
    }
}
