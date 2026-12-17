package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.model.Permissao;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public interface PermissaoService {

    List<GrupoDePermissoes> grupos(Predicate<String> visivel, Collection<String> selecionados);

    Set<Permissao> folhas(Collection<String> codigos);
}
