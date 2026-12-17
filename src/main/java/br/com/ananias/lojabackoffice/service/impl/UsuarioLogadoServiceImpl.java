package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.UsuarioLogadoFiltroDTO;
import br.com.ananias.lojabackoffice.dto.UsuarioLogadoListaDTO;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.Concessao;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import br.com.ananias.lojabackoffice.specifications.OrdenacaoUtil;
import br.com.ananias.lojabackoffice.specifications.UsuarioLogadoSpecification;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UsuarioLogadoServiceImpl implements UsuarioLogadoService {

    private final SessionRegistry sessionRegistry;
    private final UsuarioRepository usuarioRepository;
    private final Acesso acesso;
    private final Concessao concessao;
    private final Validator validator;

    @Transactional(readOnly = true)
    @Override
    public Page<UsuarioLogadoListaDTO> buscaPaginada(UsuarioLogadoFiltroDTO filtro) {
        acesso.exigir(CodigoPermissao.SESSAO_VISUALIZAR);
        conferir(filtro);
        Map<String, List<SessionInformation>> sessoesPorLogin = obterSessoesDosUsuariosLogados();

        Sort ordenacao = Sort.by(Sort.Order.asc("nome"), Sort.Order.asc("login"));
        ordenacao = OrdenacaoUtil.criar(filtro.getSortBy(), ordenacao);

        Pageable page = PageRequest.of(filtro.getQtdRegistros(), filtro.getPageSize(), ordenacao);

        if (sessoesPorLogin.isEmpty()) {
            return Page.empty(page);
        }

        Specification<Usuario> restricoes = UsuarioLogadoSpecification.build(sessoesPorLogin.keySet(), filtro);
        Page<UsuarioLogadoListaDTO> pagina = usuarioRepository.findAll(restricoes, page).map(this::paraLista);
        String sessaoAtual = sessaoAtual();
        for (UsuarioLogadoListaDTO linha : pagina.getContent()) {
            List<SessionInformation> sessoes = sessoesPorLogin.get(linha.getLogin());
            linha.setQuantidadeDeSessoes(sessoes.size());
            linha.setUltimaRequisicao(sessoes.stream().map(SessionInformation::getLastRequest)
                    .max(Comparable::compareTo).orElse(null));
            linha.setAtual(sessoes.stream().anyMatch(sessao -> sessao.getSessionId().equals(sessaoAtual)));
        }
        return pagina;
    }

    @Transactional(readOnly = true)
    @Override
    public void invalidarSessaoPorLogin(String login) {
        acesso.exigir(CodigoPermissao.SESSAO_ENCERRAR);
        if (!StringUtils.hasText(login)) {
            return;
        }
        boolean proprio = acesso.usuario().map(UsuarioLogado::getUsername).filter(login::equals).isPresent();
        if (proprio) {
            throw new NegocioException("Para encerrar a sua própria sessão, use Sair.");
        }
        Usuario usuario = usuarioRepository.findByLogin(login).orElse(null);
        if (usuario == null) {
            return;
        }
        if (!concessao.podeGerir(usuario)) {
            throw new AccessDeniedException("Usuário fora da concessão do operador");
        }

        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (!(principal instanceof UsuarioLogado usuarioLogado) || !login.equals(usuarioLogado.getUsername())) {
                continue;
            }
            for (SessionInformation sessionInformation : sessionRegistry.getAllSessions(principal, false)) {
                sessionInformation.expireNow();
            }
        }
    }

    @Override
    public void encerrarDoUsuarioAoConfirmar(Long usuarioId) {
        String manter = sessaoAtual();
        Runnable encerramento = () -> encerrarDoUsuario(usuarioId, manter);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    encerramento.run();
                }
            });
        } else {
            encerramento.run();
        }
    }

    void encerrarDoUsuario(Long usuarioId, String manter) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UsuarioLogado usuario && Objects.equals(usuario.getId(), usuarioId)) {
                for (SessionInformation sessao : sessionRegistry.getAllSessions(principal, false)) {
                    if (!sessao.getSessionId().equals(manter)) {
                        sessao.expireNow();
                    }
                }
            }
        }
    }

    private UsuarioLogadoListaDTO paraLista(Usuario usuario) {
        UsuarioLogadoListaDTO linha = new UsuarioLogadoListaDTO(usuario);
        linha.setGerivel(concessao.podeGerir(usuario));
        return linha;
    }

    private Map<String, List<SessionInformation>> obterSessoesDosUsuariosLogados() {
        Map<String, List<SessionInformation>> sessoesPorLogin = new HashMap<>();
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            List<SessionInformation> sessoes = sessionRegistry.getAllSessions(principal, false);
            if (sessoes == null || sessoes.isEmpty()) {
                continue;
            }
            if (principal instanceof UsuarioLogado usuarioLogado) {
                sessoesPorLogin.computeIfAbsent(usuarioLogado.getUsername(), login -> new ArrayList<>())
                        .addAll(sessoes);
            }
        }
        return sessoesPorLogin;
    }

    private static String sessaoAtual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpSession sessao = atributos.getRequest().getSession(false);
            if (sessao != null) {
                return sessao.getId();
            }
        }
        return null;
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
