package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.OpcaoPerfil;
import br.com.ananias.lojabackoffice.dto.UsuarioFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioForm;
import br.com.ananias.lojabackoffice.dto.UsuarioListaDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioResumo;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.service.UsuarioService;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.specifications.UsuarioSpecification;
import br.com.ananias.lojabackoffice.util.TemaUtil;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder codificador;
    private final Acesso acesso;
    private final Concessao concessao;
    private final UsuarioLogadoService sessoes;
    private final Validator validator;

    @Transactional(readOnly = true)
    @Override
    public Page<UsuarioListaDTO> buscaPaginada(UsuarioFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.USUARIO_VISUALIZAR);
        conferir(filtro);
        Specification<Usuario> especificacao = UsuarioSpecification.build(filtro);
        if (!acesso.isAdministrador()) {
            especificacao = especificacao.and(UsuarioSpecification.semNenhumDosPerfis(perfisForaDaConcessao()));
        }
        return usuarios.findAll(especificacao, paginacao(filtro)).map(UsuarioListaDTO::new);
    }

    private Set<Long> perfisForaDaConcessao() {
        return perfis.findAllComPermissoes().stream()
                .filter(perfil -> !concessao.podeGerir(perfil))
                .map(Perfil::getId)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    @Override
    public UsuarioResumo detalhar(Long id) {
        acesso.exigir(CodigoPermissao.USUARIO_VISUALIZAR);
        Usuario usuario = encontrar(id);
        exigirGerivel(usuario);
        return new UsuarioResumo(usuario);
    }

    @Override
    public UsuarioForm paraIncluir() {
        acesso.exigir(CodigoPermissao.USUARIO_INCLUIR);
        return new UsuarioForm();
    }

    @Transactional(readOnly = true)
    @Override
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
    @Override
    public List<OpcaoPerfil> opcoesDePerfil() {
        exigirCadastro();
        return perfis.findAllComPermissoes().stream()
                .filter(concessao::podeGerir)
                .map(OpcaoPerfil::new)
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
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

    @Override
    public Long incluir(UsuarioForm form) {
        acesso.exigir(CodigoPermissao.USUARIO_INCLUIR);
        conferir(form);
        String login = Usuario.normalizarLogin(form.getLogin());
        if (!Usuario.loginValido(login)) {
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
        Usuario usuario = new Usuario(login, form.getNome().strip());
        usuario.trocarSenha(codificador.encode(form.getSenha()));
        usuario.setAtivo(form.isAtivo());
        usuario.trocarPerfis(escolhidos);
        return usuarios.saveAndFlush(usuario).getId();
    }

    @Override
    public void alterar(UsuarioForm form) {
        acesso.exigir(CodigoPermissao.USUARIO_ALTERAR);
        Usuario usuario = encontrar(form.getId());
        exigirGerivel(usuario);
        if (!Objects.equals(usuario.getVersao(), form.getVersao())) {
            throw new NegocioException("Este usuário foi alterado por outra pessoa. Abra-o de novo para continuar.");
        }
        conferir(form);
        boolean proprio = usuario.getId().equals(acesso.usuario().map(UsuarioLogado::getId).orElse(null));
        if (proprio && !form.isAtivo()) {
            throw new NegocioException("Você não pode inativar o seu próprio usuário.");
        }

        boolean trocaSenha = StringUtils.hasText(form.getSenha()) || StringUtils.hasText(form.getConfirmacao());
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

    @Override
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
        boolean cadastra = acesso.tem(CodigoPermissao.USUARIO_INCLUIR) || acesso.tem(CodigoPermissao.USUARIO_ALTERAR);
        if (!cadastra) {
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

    private static Pageable paginacao(UsuarioFiltroDTO filtro) {
        Sort ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), Sort.by("nome", "login"));
        return PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);
    }

    @Override
    public void gravarTema(String tema) {
        acesso.exigir(CodigoPermissao.APARENCIA_ALTERAR);
        if (tema == null || !TemaUtil.TEMAS.contains(tema)) {
            throw new NegocioException("Tema inválido.");
        }
        Usuario usuario = encontrar(acesso.exigirUsuario().getId());
        usuario.setTema(tema);
        usuarios.flush();
    }

    @Override
    public void criarPrimeiroAdministrador(String login, String senha) {
        if (usuarios.count() > 0) {
            return;
        }
        String normalizado = Usuario.normalizarLogin(login);
        if (normalizado.isEmpty() || senha == null || senha.isEmpty()) {
            log.warn("Nenhum usuário cadastrado. Defina LOJA_BO_ADMIN_LOGIN e LOJA_BO_ADMIN_SENHA para criar o "
                    + "primeiro administrador.");
            return;
        }
        if (!Usuario.loginValido(normalizado)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_LOGIN inválido: use de 3 a 60 caracteres entre letras sem "
                    + "acento, números, ponto, hífen, sublinhado ou @.");
        }
        if (!RegraDeSenha.atende(senha)) {
            throw new IllegalStateException("LOJA_BO_ADMIN_SENHA não atende à regra. " + RegraDeSenha.DESCRICAO);
        }
        Perfil administrador = perfis.findFirstByAdministradorTrueOrderById()
                .orElseThrow(() -> new IllegalStateException("Perfil administrador não encontrado."));
        Usuario usuario = new Usuario(normalizado, "Administrador");
        usuario.trocarSenha(codificador.encode(senha));
        usuario.trocarPerfis(Set.of(administrador));
        usuarios.save(usuario);
        log.info("Primeiro administrador criado com o login '{}'.", normalizado);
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
