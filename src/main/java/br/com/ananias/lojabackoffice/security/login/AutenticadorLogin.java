package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.exception.LimiteAtingidoException;
import br.com.ananias.lojabackoffice.exception.SemVagaException;
import br.com.ananias.lojabackoffice.exception.ServicoOcupadoException;
import br.com.ananias.lojabackoffice.exception.TentativasExcedidasException;
import br.com.ananias.lojabackoffice.util.Textos;
import br.com.ananias.lojabackoffice.security.Autoridades;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;

@Component
public class AutenticadorLogin implements AuthenticationManager {

    private static final Logger LOG = LoggerFactory.getLogger(AutenticadorLogin.class);

    private final UsuarioRepository usuarios;
    private final ConferenciaSenha conferenciaSenha;
    private final ContadorDeTentativas<String> falhasPorIp;
    private final ContadorDeTentativas<Origem> falhasPorLogin;

    public AutenticadorLogin(UsuarioRepository usuarios, ConferenciaSenha conferenciaSenha, Clock relogio) {
        this.usuarios = usuarios;
        this.conferenciaSenha = conferenciaSenha;
        this.falhasPorIp = new ContadorDeTentativas<>(SegurancaConst.FALHAS_POR_IP,
                SegurancaConst.JANELA_DE_FALHAS, SegurancaConst.MAXIMO_DE_ENTRADAS, relogio);
        this.falhasPorLogin = new ContadorDeTentativas<>(SegurancaConst.FALHAS_POR_LOGIN_E_IP,
                SegurancaConst.JANELA_DE_FALHAS, SegurancaConst.MAXIMO_DE_ENTRADAS, relogio);
    }

    @Override
    public Authentication authenticate(Authentication pedido) {
        String login = Textos.normalizarLogin(pedido.getPrincipal() == null ? null : pedido.getPrincipal().toString());
        String senha = pedido.getCredentials() == null ? null : pedido.getCredentials().toString();
        String ip = pedido.getDetails() instanceof WebAuthenticationDetails detalhes
                && detalhes.getRemoteAddress() != null ? detalhes.getRemoteAddress() : "";
        Origem origem = new Origem(login, ip);

        ContadorDeTentativas<String>.Reserva doIp;
        ContadorDeTentativas<Origem>.Reserva doLogin;
        try {
            doIp = falhasPorIp.reservar(ip);
        } catch (LimiteAtingidoException e) {
            LOG.info("Login recusado para '{}' de {}: limite de falhas do IP.", Textos.paraLog(login), Textos.paraLog(ip));
            throw new TentativasExcedidasException();
        }
        try {
            doLogin = falhasPorLogin.reservar(origem);
        } catch (LimiteAtingidoException e) {
            doIp.devolver();
            LOG.info("Login recusado para '{}' de {}: limite de falhas do usuário.", Textos.paraLog(login),
                    Textos.paraLog(ip));
            throw new TentativasExcedidasException();
        }

        UsuarioLogado usuario;
        try {
            usuario = conferir(login, senha);
        } catch (SemVagaException e) {
            doLogin.devolver();
            doIp.devolver();
            LOG.warn("Login recusado para '{}': sem vaga para conferir a senha.", Textos.paraLog(login));
            throw new ServicoOcupadoException();
        }
        falhasPorLogin.limpar(origem);
        doIp.devolver();
        LOG.info("Login aceito para '{}' de {}.", Textos.paraLog(login), Textos.paraLog(ip));
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities());
    }

    private UsuarioLogado conferir(String login, String senha) {
        boolean entradaValida = Textos.loginValido(login) && Textos.senhaCabe(senha) && !Textos.temControle(senha);
        Optional<Usuario> encontrado;
        boolean senhaCorreta;
        try (ConferenciaSenha.Vaga vaga = conferenciaSenha.reservar()) {
            encontrado = entradaValida ? usuarios.findByLogin(login) : Optional.empty();
            senhaCorreta = encontrado.isPresent()
                    ? vaga.confere(senha, encontrado.get().getSenha())
                    : vaga.confereSemUsuario(senha);
        }

        if (!entradaValida) {
            throw falha(login, "login ou senha fora do formato");
        }
        if (encontrado.isEmpty()) {
            throw falha(login, "usuário inexistente");
        }
        if (!senhaCorreta) {
            throw falha(login, "senha incorreta");
        }

        Usuario usuario = usuarios.buscarComPermissoes(encontrado.get().getId())
                .orElseThrow(() -> falha(login, "usuário removido durante o login"));
        if (!usuario.isAtivo()) {
            throw falha(login, "usuário inativo");
        }
        if (!Autoridades.temPerfilAtivo(usuario)) {
            throw falha(login, "sem perfil ativo");
        }
        return new UsuarioLogado(usuario.getId(), usuario.getLogin(), usuario.getNome(), Autoridades.de(usuario));
    }

    private static BadCredentialsException falha(String login, String motivo) {
        LOG.info("Login recusado para '{}': {}.", Textos.paraLog(login), motivo);
        return new BadCredentialsException(SegurancaConst.MENSAGEM_FALHA);
    }

    private record Origem(String login, String ip) {
    }
}
