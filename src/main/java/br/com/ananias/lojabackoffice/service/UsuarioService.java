package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.util.Consultas;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.util.Validacao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder codificador;
    private final Acesso acesso;
    private final Concessao concessao;
    private final SessoesService sessoes;
    private final Validacao validacao;

    public UsuarioService(UsuarioRepository usuarios, PerfilRepository perfis, PasswordEncoder codificador,
                          Acesso acesso, Concessao concessao, SessoesService sessoes, Validacao validacao) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.codificador = codificador;
        this.acesso = acesso;
        this.concessao = concessao;
        this.sessoes = sessoes;
        this.validacao = validacao;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumo> listar(String texto, Boolean ativo) {
        acesso.exigir(CodigoPermissao.USUARIO_VISUALIZAR);
        if (!Consultas.vazio(texto) && (texto.length() > 120 || Textos.temControle(texto))) {
            throw new NegocioException("Filtro inválido.");
        }
        Specification<Usuario> filtro = (raiz, consulta, criterios) -> {
            List<Predicate> condicoes = new ArrayList<>();
            if (!Consultas.vazio(texto)) {
                String padrao = Consultas.padraoContendo(texto);
                condicoes.add(criterios.or(
                        criterios.like(criterios.lower(raiz.get("login")), padrao, '\\'),
                        criterios.like(criterios.lower(raiz.get("nome")), padrao, '\\')));
            }
            if (ativo != null) {
                condicoes.add(criterios.equal(raiz.get("ativo"), ativo));
            }
            return criterios.and(condicoes.toArray(Predicate[]::new));
        };
        return usuarios.findAll(filtro, Sort.by("nome", "login")).stream()
                .filter(concessao::podeGerir)
                .map(usuario -> new UsuarioResumo(usuario))
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.USUARIO_VISUALIZAR);
        Usuario usuario = encontrar(id);
        exigirGerivel(usuario);
        return new UsuarioResumo(usuario);
    }

    public UsuarioForm paraIncluir() {
        acesso.exigir(CodigoPermissao.USUARIO_INCLUIR);
        return new UsuarioForm();
    }

    @Transactional(readOnly = true)
    public UsuarioForm paraAlterar(Long id) {
        acesso.exigir(CodigoPermissao.USUARIO_ALTERAR);
        Usuario usuario = encontrar(id);
        exigirGerivel(usuario);
        UsuarioForm form = new UsuarioForm();
        form.setId(usuario.getId());
        form.setVersao(usuario.getVersao());
        form.setLogin(usuario.getLogin());
        form.setNome(usuario.getNome());
        form.setAtivo(usuario.isAtivo());
        form.setPerfis(usuario.getPerfis().stream().filter(concessao::podeGerir).map(Perfil::getId).toList());
        return form;
    }

    @Transactional(readOnly = true)
    public List<OpcaoPerfil> opcoesDePerfil() {
        exigirCadastro();
        return perfis.findAllComPermissoes().stream()
                .filter(concessao::podeGerir)
                .map(perfil -> new OpcaoPerfil(perfil.getId(), perfil.getNome(), perfil.isAtivo(),
                        perfil.isAdministrador()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> perfisFixos(Long usuarioId) {
        exigirCadastro();
        if (usuarioId == null) {
            return List.of();
        }
        Usuario usuario = encontrar(usuarioId);
        exigirGerivel(usuario);
        return usuario.getPerfis().stream()
                .filter(perfil -> !concessao.podeGerir(perfil))
                .map(Perfil::getNome)
                .sorted(Comparator.comparing(String::toLowerCase))
                .toList();
    }

    public Long incluir(UsuarioForm form) {
        acesso.exigir(CodigoPermissao.USUARIO_INCLUIR);
        validacao.conferir(form);
        String login = Textos.normalizarLogin(form.getLogin());
        if (!Textos.loginValido(login)) {
            throw new NegocioException("Login inválido.");
        }
        if (usuarios.existsByLogin(login)) {
            throw new NegocioException("Já existe um usuário com este login.");
        }
        RegraDeSenha.conferir(form.getSenha(), form.getConfirmacao());
        Set<Perfil> escolhidos = perfisPermitidos(form.getPerfis());
        if (escolhidos.isEmpty()) {
            throw new NegocioException("Escolha ao menos um perfil.");
        }
        Usuario usuario = new Usuario(login, form.getNome().strip(), codificador.encode(form.getSenha()));
        usuario.setAtivo(form.isAtivo());
        usuario.trocarPerfis(escolhidos);
        return usuarios.saveAndFlush(usuario).getId();
    }

    public void alterar(UsuarioForm form) {
        acesso.exigir(CodigoPermissao.USUARIO_ALTERAR);
        Usuario usuario = encontrar(form.getId());
        exigirGerivel(usuario);
        if (!Objects.equals(usuario.getVersao(), form.getVersao())) {
            throw new NegocioException("Este usuário foi alterado por outra pessoa. Abra-o de novo para continuar.");
        }
        validacao.conferir(form);
        boolean proprio = usuario.getId().equals(acesso.usuario().map(UsuarioLogado::getId).orElse(null));
        if (proprio && !form.isAtivo()) {
            throw new NegocioException("Você não pode inativar o seu próprio usuário.");
        }

        boolean trocaSenha = !Consultas.vazio(form.getSenha()) || !Consultas.vazio(form.getConfirmacao());
        if (trocaSenha && proprio) {
            throw new NegocioException("Para trocar a sua própria senha, use Alterar senha.");
        }
        if (trocaSenha) {
            RegraDeSenha.conferir(form.getSenha(), form.getConfirmacao());
        }

        Set<Perfil> novos = new HashSet<>(perfisPermitidos(form.getPerfis()));
        usuario.getPerfis().stream().filter(perfil -> !concessao.podeGerir(perfil)).forEach(novos::add);
        if (novos.isEmpty()) {
            throw new NegocioException("Escolha ao menos um perfil.");
        }

        boolean mudouAcesso = trocaSenha || usuario.isAtivo() != form.isAtivo()
                || !novos.equals(new HashSet<>(usuario.getPerfis()));
        usuario.setNome(form.getNome().strip());
        usuario.setAtivo(form.isAtivo());
        usuario.trocarPerfis(novos);
        if (trocaSenha) {
            usuario.trocarSenha(codificador.encode(form.getSenha()));
        }
        usuarios.flush();
        garantirAdministradorAtivo();
        if (mudouAcesso) {
            sessoes.encerrarDoUsuarioAoConfirmar(usuario.getId());
        }
    }

    public void excluir(Long id) {
        acesso.exigir(CodigoPermissao.USUARIO_EXCLUIR);
        Usuario usuario = encontrar(id);
        if (usuario.getId().equals(acesso.usuario().map(UsuarioLogado::getId).orElse(null))) {
            throw new NegocioException("Você não pode excluir o seu próprio usuário.");
        }
        exigirGerivel(usuario);
        try {
            usuarios.delete(usuario);
            usuarios.flush();
        } catch (DataIntegrityViolationException e) {
            throw new NegocioException("Este usuário tem registros ligados a ele. Inative-o em vez de excluir.");
        }
        garantirAdministradorAtivo();
        sessoes.encerrarDoUsuarioAoConfirmar(id);
    }

    private Usuario encontrar(Long id) {
        if (id == null) {
            throw new NegocioException("Usuário não encontrado.");
        }
        return usuarios.findById(id).orElseThrow(() -> new NegocioException("Usuário não encontrado."));
    }

    private void exigirGerivel(Usuario usuario) {
        if (!concessao.podeGerir(usuario)) {
            throw new AccessDeniedException("Usuário com permissões acima das do operador");
        }
    }

    private void exigirCadastro() {
        if (!acesso.tem(CodigoPermissao.USUARIO_INCLUIR) && !acesso.tem(CodigoPermissao.USUARIO_ALTERAR)) {
            throw new AccessDeniedException("Sem permissão de cadastro de usuário");
        }
    }

    private Set<Perfil> perfisPermitidos(List<Long> ids) {
        Set<Perfil> escolhidos = new HashSet<>();
        for (Long id : new HashSet<>(ids)) {
            Perfil perfil = perfis.findById(id).orElseThrow(() -> new NegocioException("Perfil não encontrado."));
            if (!concessao.podeGerir(perfil)) {
                throw new AccessDeniedException("Perfil acima das permissões do operador");
            }
            escolhidos.add(perfil);
        }
        return escolhidos;
    }

    private void garantirAdministradorAtivo() {
        if (usuarios.contarAdministradoresAtivos() == 0) {
            throw new NegocioException("É preciso manter ao menos um usuário administrador ativo.");
        }
    }
}
