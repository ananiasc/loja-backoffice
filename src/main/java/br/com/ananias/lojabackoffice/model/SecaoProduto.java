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
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "secao_produto", schema = "public")
@Audited(withModifiedFlag = true)
@AuditTable(value = "secao_produto_aud", schema = "auditoria")
public class SecaoProduto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "secao_id", nullable = false, updatable = false)
    private Secao secao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false, updatable = false)
    private Produto produto;

    @Column(nullable = false)
    private int ordem;

    protected SecaoProduto() {
    }

    SecaoProduto(Secao secao, Produto produto) {
        this.secao = secao;
        this.produto = produto;
    }

    public Long getId() {
        return id;
    }

    public Secao getSecao() {
        return secao;
    }

    public Produto getProduto() {
        return produto;
    }

    public int getOrdem() {
        return ordem;
    }

    void setOrdem(int ordem) {
        this.ordem = ordem;
    }
}
