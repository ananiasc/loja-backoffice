package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class SessoesService {

    private final SessionRegistry registro;
    private final Acesso acesso;

    public SessoesService(SessionRegistry registro, Acesso acesso) {
        this.registro = registro;
        this.acesso = acesso;
    }

    public List<SessaoAberta> listar() {
        acesso.exigir(CodigoPermissao.SESSAO_VISUALIZAR);
        String atual = sessaoAtual().orElse(null);
        return registro.getAllPrincipals().stream()
                .filter(UsuarioLogado.class::isInstance)
                .map(UsuarioLogado.class::cast)
                .flatMap(usuario -> registro.getAllSessions(usuario, false).stream()
                        .map(sessao -> new SessaoAberta(chaveDe(sessao.getSessionId()), usuario.getId(),
                                usuario.getUsername(), usuario.getNome(), sessao.getLastRequest().toInstant(),
                                sessao.getSessionId().equals(atual))))
                .sorted(Comparator.comparing(SessaoAberta::getNome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public void encerrar(String chave) {
        acesso.exigir(CodigoPermissao.SESSAO_ENCERRAR);
        String atual = sessaoAtual().orElse(null);
        for (Object principal : registro.getAllPrincipals()) {
            for (SessionInformation sessao : registro.getAllSessions(principal, false)) {
                if (chaveDe(sessao.getSessionId()).equals(chave)) {
                    if (sessao.getSessionId().equals(atual)) {
                        throw new NegocioException("Para encerrar a sua própria sessão, use Sair.");
                    }
                    sessao.expireNow();
                    return;
                }
            }
        }
    }

    public void encerrarDoUsuarioAoConfirmar(Long usuarioId) {
        String manter = sessaoAtual().orElse(null);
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
        for (Object principal : registro.getAllPrincipals()) {
            if (principal instanceof UsuarioLogado usuario && Objects.equals(usuario.getId(), usuarioId)) {
                for (SessionInformation sessao : registro.getAllSessions(principal, false)) {
                    if (!sessao.getSessionId().equals(manter)) {
                        sessao.expireNow();
                    }
                }
            }
        }
    }

    private static Optional<String> sessaoAtual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpSession sessao = atributos.getRequest().getSession(false);
            return Optional.ofNullable(sessao).map(HttpSession::getId);
        }
        return Optional.empty();
    }

    private static String chaveDe(String sessionId) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(sessionId.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo, 0, 16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static final class SessaoAberta implements Serializable {

        private final String chave;
        private final Long usuarioId;
        private final String login;
        private final String nome;
        private final Instant instante;
        private final boolean atual;

        SessaoAberta(String chave, Long usuarioId, String login, String nome, Instant instante, boolean atual) {
            this.chave = chave;
            this.usuarioId = usuarioId;
            this.login = login;
            this.nome = nome;
            this.instante = instante;
            this.atual = atual;
        }

        public String getChave() {
            return chave;
        }

        public Long getUsuarioId() {
            return usuarioId;
        }

        public String getLogin() {
            return login;
        }

        public String getNome() {
            return nome;
        }

        public Date getUltimaRequisicao() {
            return Date.from(instante);
        }

        public boolean isAtual() {
            return atual;
        }
    }
}
