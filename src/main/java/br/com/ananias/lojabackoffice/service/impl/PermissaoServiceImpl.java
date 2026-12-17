package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.ItemDePermissao;
import br.com.ananias.lojabackoffice.model.Permissao;
import br.com.ananias.lojabackoffice.repository.PermissaoRepository;
import br.com.ananias.lojabackoffice.service.PermissaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class PermissaoServiceImpl implements PermissaoService {

    private final PermissaoRepository repositorio;

    @Transactional(readOnly = true)
    @Override
    public List<GrupoDePermissoes> grupos(Predicate<String> visivel, Collection<String> selecionados) {
        Map<Permissao, List<ItemDePermissao>> porGrupo = new LinkedHashMap<>();
        List<Permissao> todas = repositorio.findAllComPai();
        todas.stream().filter(permissao -> permissao.getPai() == null)
                .sorted(Comparator.comparing(Permissao::getOrdem))
                .forEach(grupo -> porGrupo.put(grupo, new ArrayList<>()));
        todas.stream().filter(permissao -> permissao.getPai() != null)
                .filter(permissao -> visivel.test(permissao.getCodigo()))
                .sorted(Comparator.comparing(Permissao::getOrdem))
                .forEach(permissao -> porGrupo.get(permissao.getPai())
                        .add(new ItemDePermissao(permissao.getCodigo(), permissao.getNome())));

        List<GrupoDePermissoes> grupos = new ArrayList<>();
        porGrupo.forEach((grupo, itens) -> {
            if (!itens.isEmpty()) {
                GrupoDePermissoes novo = new GrupoDePermissoes(grupo.getNome(), itens);
                novo.setSelecionados(itens.stream().map(ItemDePermissao::getCodigo)
                        .filter(selecionados::contains).toList());
                grupos.add(novo);
            }
        });
        return grupos;
    }

    @Transactional(readOnly = true)
    @Override
    public Set<Permissao> folhas(Collection<String> codigos) {
        if (codigos.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(repositorio.findByCodigoIn(codigos).stream()
                .filter(permissao -> permissao.getPai() != null)
                .toList());
    }
}
