package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.PerfilForm;
import br.com.ananias.lojabackoffice.dto.PerfilResumo;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.util.Consultas;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.util.Validacao;
import br.com.ananias.lojabackoffice.dto.GrupoDePermissoes;
import br.com.ananias.lojabackoffice.model.Permissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional
public class PerfilService {

    private final PerfilRepository perfis;
    private final UsuarioRepository usuarios;
    private final CatalogoDePermissoes catalogo;
    private final Acesso acesso;
    private final Concessao concessao;
    private final SessoesService sessoes;
    private final Validacao validacao;

    public PerfilService(PerfilRepository perfis, UsuarioRepository usuarios, CatalogoDePermissoes catalogo,
                         Acesso acesso, Concessao concessao, SessoesService sessoes, Validacao validacao) {
        this.perfis = perfis;
        this.usuarios = usuarios;
        this.catalogo = catalogo;
        this.acesso = acesso;
        this.concessao = concessao;
        this.sessoes = sessoes;
        this.validacao = validacao;
    }

    @Transactional(readOnly = true)
    public List<PerfilResumo> listar(String texto) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        if (!Consultas.vazio(texto) && (texto.length() > 60 || Textos.temControle(texto))) {
            throw new NegocioException("Filtro inválido.");
        }
        return perfis.findAllComPermissoes().stream()
                .filter(perfil -> contemNoNome(perfil, texto))
                .filter(concessao::podeGerir)
                .map(perfil -> new PerfilResumo(perfil))
                .toList();
    }

    @Transactional(readOnly = true)
    public PerfilResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        return new PerfilResumo(perfil);
    }

    public PerfilForm paraIncluir() {
        acesso.exigir(CodigoPermissao.PERFIL_INCLUIR);
        return new PerfilForm();
    }

    @Transactional(readOnly = true)
    public List<GrupoDePermissoes> permissoesDe(Long id) {
        acesso.exigir(CodigoPermissao.PERFIL_VISUALIZAR);
        Perfil perfil = encontrar(id);
        exigirGerivel(perfil);
        Set<String> codigos = perfil.codigos();
        return catalogo.grupos(codigos::contains, codigos);
    }

    @Transactional(readOnly = true)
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
    public List<GrupoDePermissoes> gruposParaEdicao(Long id) {
        if (!acesso.tem(CodigoPermissao.PERFIL_INCLUIR) && !acesso.tem(CodigoPermissao.PERFIL_ALTERAR)) {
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
        return catalogo.grupos(concediveis::contains, selecionados);
    }

    public Long incluir(PerfilForm form, Collection<String> codigos) {
        acesso.exigir(CodigoPermissao.PERFIL_INCLUIR);
        validacao.conferir(form);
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

    public void alterar(PerfilForm form, Collection<String> codigos) {
        acesso.exigir(CodigoPermissao.PERFIL_ALTERAR);
        Perfil perfil = encontrar(form.getId());
        exigirGerivel(perfil);
        if (!Objects.equals(perfil.getVersao(), form.getVersao())) {
            throw new NegocioException("Este perfil foi alterado por outra pessoa. Abra-o de novo para continuar.");
        }
        validacao.conferir(form);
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

    private static boolean contemNoNome(Perfil perfil, String texto) {
        if (Consultas.vazio(texto)) {
            return true;
        }
        return perfil.getNome().toLowerCase(Locale.ROOT).contains(texto.strip().toLowerCase(Locale.ROOT));
    }

    private Set<Permissao> permissoesConcediveis(Collection<String> codigos) {
        Set<String> pedidos = new HashSet<>(codigos);
        Set<Permissao> encontradas = catalogo.folhas(pedidos);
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
}
