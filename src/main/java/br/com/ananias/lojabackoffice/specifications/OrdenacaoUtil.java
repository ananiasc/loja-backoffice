package br.com.ananias.lojabackoffice.specifications;

import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.springframework.data.domain.Sort;

import java.util.Map;

public final class OrdenacaoUtil {

    private OrdenacaoUtil() {
    }

    public static Sort criar(Map<String, SortMeta> sortBy, Sort ordenacao) {
        Sort resultado = ordenacao;
        if (sortBy == null) {
            return resultado;
        }
        for (SortMeta sortMeta : sortBy.values()) {
            String campoParaOrdenacao = sortMeta.getField();
            if (sortMeta.getOrder() == SortOrder.ASCENDING) {
                resultado = Sort.by(Sort.Order.asc(campoParaOrdenacao));
            }
            if (sortMeta.getOrder() == SortOrder.DESCENDING) {
                resultado = Sort.by(Sort.Order.desc(campoParaOrdenacao));
            }
        }
        return resultado;
    }
}
