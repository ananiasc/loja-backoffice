package br.com.ananias.lojabackoffice.model;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Entity
@Table(name = "secao", schema = "public")
@Audited(withModifiedFlag = true)
@AuditTable(value = "secao_aud", schema = "auditoria")
public class Secao extends Auditado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Informe o slug")
    @Size(max = 80, message = "O slug deve ter até 80 caracteres")
    @Column(nullable = false, length = 80, updatable = false)
    private String slug;

    @NotBlank(message = "Informe o título")
    @Size(max = 120, message = "O título deve ter até 120 caracteres")
    @Column(nullable = false, length = 120)
    private String titulo;

    @NotNull(message = "Informe o tipo")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private TipoSecao tipo;

    @NotNull(message = "Informe a ordem")
    @Min(value = 1, message = "A ordem deve ser 1 ou mais")
    @Column(nullable = false)
    private Integer ordem;

    @Column(nullable = false)
    private boolean ativa = true;

    @OneToMany(mappedBy = "secao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem")
    private List<SecaoProduto> itens = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public TipoSecao getTipo() {
        return tipo;
    }

    public void setTipo(TipoSecao tipo) {
        this.tipo = tipo;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public void setAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public List<SecaoProduto> getItens() {
        return List.copyOf(itens);
    }

    public boolean temProduto(Long produtoId) {
        return itens.stream().anyMatch(item -> item.getProduto().getId().equals(produtoId));
    }

    public void trocarProdutos(List<Produto> naOrdem) {
        Map<Long, SecaoProduto> atuais = itens.stream()
                .collect(Collectors.toMap(item -> item.getProduto().getId(), Function.identity()));
        List<SecaoProduto> novos = new ArrayList<>();
        for (Produto produto : naOrdem) {
            SecaoProduto item = atuais.get(produto.getId());
            if (item == null) {
                item = new SecaoProduto(this, produto);
            }
            item.setOrdem(novos.size() + 1);
            novos.add(item);
        }
        itens.clear();
        itens.addAll(novos);
    }

    public void retirarProdutos() {
        itens.clear();
    }
}
