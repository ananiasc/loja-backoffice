package br.com.ananias.lojabackoffice.lazy;

import br.com.ananias.lojabackoffice.dto.BaseLazyFiltroDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.util.jsf.FacesUtil;
import br.com.ananias.lojabackoffice.util.jsf.UtilMensagens;
import lombok.Getter;
import lombok.Setter;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.springframework.data.domain.Page;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public abstract class GenericLazyDataModel<F extends BaseLazyFiltroDTO, R> extends LazyDataModel<R> {

    @Serial
    private static final long serialVersionUID = 1L;

    @Getter
    @Setter
    private F filtro;

    private final List<R> datasource = new ArrayList<>();

    private final transient Function<R, Object> rowKeyProvider;

    protected GenericLazyDataModel(Function<R, Object> rowKeyProvider) {
        this.rowKeyProvider = rowKeyProvider;
    }

    protected abstract Page<R> buscar(F filtro);

    @Override
    public List<R> load(int first, int pageSize, Map<String, SortMeta> sortBy, Map<String, FilterMeta> filterBy) {
        this.datasource.clear();
        this.setRowCount(0);
        if (filtro == null) {
            this.setWrappedData(this.datasource);
            return this.datasource;
        }

        filtro.prepararPaginacao(first, pageSize);
        filtro.prepararFiltros(sortBy, filterBy);

        try {
            Page<R> buscaPaginada = buscar(filtro);
            if (buscaPaginada != null) {
                this.setRowCount(Math.toIntExact(buscaPaginada.getTotalElements()));
                this.datasource.addAll(buscaPaginada.getContent());
            }
        } catch (NegocioException e) {
            UtilMensagens.mensagemError(e.getMessage());
            FacesUtil.validationFailed();
        }

        this.setWrappedData(this.datasource);
        return this.datasource;
    }

    @Override
    public String getRowKey(R objeto) {
        if (objeto == null) {
            return null;
        }
        Object rowKey = rowKeyProvider.apply(objeto);
        if (rowKey == null) {
            return null;
        }
        return rowKey.toString();
    }

    @Override
    public R getRowData(String rowKey) {
        return this.datasource.stream().filter(objeto -> Objects.equals(getRowKey(objeto), rowKey)).findFirst()
                .orElse(null);
    }

    @Override
    public int count(Map<String, FilterMeta> filterBy) {
        return getRowCount();
    }
}
