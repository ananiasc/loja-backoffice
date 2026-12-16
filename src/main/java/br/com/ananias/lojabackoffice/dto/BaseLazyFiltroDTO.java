package br.com.ananias.lojabackoffice.dto;

import lombok.Data;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.SortMeta;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

@Data
public abstract class BaseLazyFiltroDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int first;

    private int pageSize = 10;

    private Map<String, SortMeta> sortBy = Map.of();

    private Map<String, FilterMeta> filterBy = Map.of();

    public int getQtdRegistros() {
        if (pageSize <= 0) {
            return 0;
        }
        return first / pageSize;
    }

    public void prepararPaginacao(int first, int pageSize) {
        this.first = first;
        this.pageSize = pageSize;
    }

    public void prepararFiltros(Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        this.sortBy = Map.of();
        if (sortBy != null) {
            this.sortBy = sortBy;
        }
        this.filterBy = Map.of();
        if (filterBy != null) {
            this.filterBy = filterBy;
        }
    }
}
