package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.dto.PerfilFiltroDTO;
import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilListaDTO;
import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Permissao;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.service.PerfilService;
import br.com.ananias.lojabackoffice.service.PermissaoService;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.specifications.PerfilSpecification;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class PerfilServiceImpl implements PerfilService {

    private final PerfilRepository perfis;
    private final UsuarioRepository usuarios;
    private final PermissaoService permissoes;
    private final Acesso acesso;
    private final Concessao concessao;
    private final UsuarioLogadoService sessoes;
    private final Validator validator;

    @Transactional(readOnly = true)
    @Override
    public Page<PerfilListaDTO> buscaPaginada(PerfilFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        conferir(filtro);
        Specification<Perfil> especificacao = PerfilSpecification.build(filtro);
        if (!acesso.isAdministrador()) {
            Set<Long> foraDaConcessao = perfis.findAllComPermissoes().stream()
                    .filter(perfil -> !concessao.podeGerir(perfil))
                    .map(Perfil::getId)
                    .collect(Collectors.toSet());
            especificacao = especificacao.and(PerfilSpecification.foraDe(foraDaConcessao));
        }
        return perfis.findAll(especificacao, paginacao(filtro)).map(PerfilListaDTO::new);
    }

    @Transactional(readOnly = true)
    @Override
    public PerfilResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        return new PerfilResumo(perfil);
    }

    @Override
    public PerfilForm paraIncluir() {
        acesso.exigir(CodigoPermissao.PERFIL_INCLUIR);
        return new PerfilForm();
    }

    @Transactional(readOnly = true)
    @Override
    public List<GrupoDePermissoes> permissoesDe(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        Set<String> codigos = perfil.codigos();
        return permissoes.grupos(codigos::contains, codigos);
    }

    @Transactional(readOnly = true)
    @Override
    public PerfilForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_ALTERAR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        PerfilForm form = new PerfilForm();
        form.setId(perfil.getId());
        form.setVersao(perfil.getVersao());
        form.setNome(perfil.getNome());
        form.setAtivo(perfil.isAtivo());
        form.setAdministrador(perfil.isAdministrador());
        return form;
    }

    @Transactional(readOnly = true)
    @Override
    public List<GrupoDePermissoes> gruposParaEdicao(Long id) {
        boolean cadastra = acesso.tem(CodigoPermissao.PERFIL_INCLUIR) || acesso.tem(CodigoPermissao.PERFIL_ALTERAR);
        if (!cadastra) {
            throw new AccessDeniedException("Sem permissão de cadastro de perfil");
        }
        Set<String> selecionados = Set.of();
        if (id != null) {
            acesso.exigir(CodigoPermissao.PERFIL_ALTERAR);
            Perfil perfil = encontrar(id);
            exigirGerivel(perfil);
            selecionados = perfil.codigos();
        }
        Set<String> concediveis = concessao.codigosConcediveis();
        return permissoes.grupos(concediveis::contains, selecionados);
    }

    @Override
    public Long incluir(PerfilForm form, Collection<String> codigos) {
        acesso.exigir(CodigoPermissao.PERFIL_INCLUIR);
        conferir(form);
        String nome = form.getNome().strip();
        if (perfis.existeNome(nome, null)) {
            throw new NegocioException("Já existe um perfil com este nome.");
        }
        if (form.isAdministrador() && !acesso.isAdministrador()) {
            throw new AccessDeniedException("Só administrador cria perfil administrador");
        }
        Perfil perfil = new Perfil();
        perfil.setNome(nome);
        perfil.setAtivo(form.isAtivo());
        perfil.setAdministrador(form.isAdministrador());
        perfil.trocarPermissoes(permissoesConcediveis(codigos));
        return perfis.saveAndFlush(perfil).getId();
    }

    @Override
    public void alterar(PerfilForm form, Collection<String> codigos) {
        acesso.exigir(CodigoPermissao.PERFIL_ALTERAR);
        Perfil perfil = encontrar(form.getId());
        exigirGerivel(perfil);
        if (!Objects.equals(perfil.getVersao(), form.getVersao())) {
            throw new NegocioException("Este perfil foi alterado por outra pessoa. Abra-o de novo para continuar.");
        }
        conferir(form);
        if (perfil.isAdministrador() != form.isAdministrador() && !acesso.isAdministrador()) {
            throw new AccessDeniedException("Só administrador altera a marca de administrador");
        }
        String nome = form.getNome().strip();
        if (perfis.existeNome(nome, perfil.getId())) {
            throw new NegocioException("Já existe um perfil com este nome.");
        }
        Set<Permissao> novas = permissoesConcediveis(codigos);
        boolean mudouAcesso = perfil.isAtivo() != form.isAtivo()
                || perfil.isAdministrador() != form.isAdministrador()
                || !novas.equals(new HashSet<>(perfil.getPermissoes()));
        perfil.setNome(nome);
        perfil.setAtivo(form.isAtivo());
        perfil.setAdministrador(form.isAdministrador());
        perfil.trocarPermissoes(novas);
        perfis.flush();
        if (usuarios.contarAdministradoresAtivos() == 0) {
            throw new NegocioException("É preciso manter ao menos um usuário administrador ativo.");
        }
        if (mudouAcesso) {
            usuarios.idsComPerfil(perfil.getId()).forEach(sessoes::encerrarDoUsuarioAoConfirmar);
        }
    }

    @Override
    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_EXCLUIR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        if (usuarios.existeComPerfil(perfil.getId())) {
            throw new NegocioException("Há usuários com este perfil. Retire o perfil deles antes de excluir.");
        }
        perfis.delete(perfil);
        perfis.flush();
    }

    private Set<Permissao> permissoesConcediveis(Collection<String> codigos) {
        Set<String> pedidos = new HashSet<>(codigos);
        Set<Permissao> encontradas = permissoes.folhas(pedidos);
        if (encontradas.size() != pedidos.size()) {
            throw new NegocioException("Permissão desconhecida.");
        }
        if (!concessao.podeConceder(pedidos)) {
            throw new AccessDeniedException("Permissão acima das do operador");
        }
        return encontradas;
    }

    private Perfil encontrar(Long id) {
        if (id == null) {
            throw new NegocioException("Perfil não encontrado.");
        }
        return perfis.buscarComPermissoes(id).orElseThrow(() -> new NegocioException("Perfil não encontrado."));
    }

    private void exigirGerivel(Perfil perfil) {
        if (!concessao.podeGerir(perfil)) {
            throw new AccessDeniedException("Perfil acima das permissões do operador");
        }
    }

    private static Pageable paginacao(PerfilFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("nome"));
        return PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);
    }

    private void conferir(Object objeto) {
        validator.validate(objeto).stream()
                .min(Comparator.comparing(violacao -> violacao.getPropertyPath().toString()))
                .map(ConstraintViolation::getMessage)
                .ifPresent(mensagem -> {
                    throw new NegocioException(mensagem);
                });
    }
}
