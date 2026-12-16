package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Autoridades;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Component
public class AutenticadorLogin implements AuthenticationManager {

    private static final Pattern CARACTERE_DE_CONTROLE = Pattern.compile("\\p{Cntrl}");
    private static final int LIMITE_NO_LOG = 80;

    private final UsuarioRepository usuarios;
    private final ConferenciaSenha conferenciaSenha;
    private final ContadorDeTentativas<String> falhasPorIp;
    private final ContadorDeTentativas<OrigemDoLogin> falhasPorLogin;

    public AutenticadorLogin(UsuarioRepository usuarios, ConferenciaSenha conferenciaSenha, Clock relogio) {
        this.usuarios = usuarios;
        this.conferenciaSenha = conferenciaSenha;
        this.falhasPorIp = new ContadorDeTentativas<>(regra(SegurancaConst.FALHAS_POR_IP), relogio);
        this.falhasPorLogin = new ContadorDeTentativas<>(regra(SegurancaConst.FALHAS_POR_LOGIN_E_IP), relogio);
    }

    @Override
    public Authentication authenticate(Authentication pedido) {
        String login = Usuario.normalizarLogin(textoDe(pedido.getPrincipal()));
        String senha = textoDe(pedido.getCredentials());
        String ip = ipDe(pedido);
        OrigemDoLogin origem = new OrigemDoLogin(login, ip);

        ReservaDeTentativa doIp = falhasPorIp.reservar(ip).orElse(null);
        if (doIp == null) {
            log.info("Login recusado para '{}' de {}: bloqueado temporariamente por falhas do IP.", paraLog(login),
                    paraLog(ip));
            throw new BadCredentialsException(SegurancaConst.MENSAGEM_FALHA);
        }
        ReservaDeTentativa doLogin = falhasPorLogin.reservar(origem).orElse(null);
        if (doLogin == null) {
            doIp.devolver();
            log.info("Login recusado para '{}' de {}: bloqueado temporariamente por falhas do usuário.",
                    paraLog(login), paraLog(ip));
            throw new BadCredentialsException(SegurancaConst.MENSAGEM_FALHA);
        }

        UsuarioLogado usuario;
        try {
            usuario = conferir(login, senha);
        } catch (AuthenticationServiceException e) {
            doLogin.devolver();
            doIp.devolver();
            log.warn("Login recusado para '{}': sem vaga para conferir a senha.", paraLog(login));
            throw e;
        }
        falhasPorLogin.limpar(origem);
        doIp.devolver();
        log.info("Login aceito para '{}' de {}.", paraLog(login), paraLog(ip));
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities());
    }

    private UsuarioLogado conferir(String login, String senha) {
        boolean entradaValida = Usuario.loginValido(login) && RegraDeSenha.cabe(senha) && !RegraDeSenha.temCaractereDeControle(senha);
        Optional<Usuario> encontrado;
        boolean senhaCorreta;
        try (VagaDeConferencia vaga = conferenciaSenha.reservar()) {
            encontrado = Optional.empty();
            if (entradaValida) {
                encontrado = usuarios.findByLogin(login);
            }
            if (encontrado.isPresent()) {
                senhaCorreta = vaga.confere(senha, encontrado.get().getSenha());
            } else {
                senhaCorreta = vaga.confereSemUsuario(senha);
            }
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
        return new UsuarioLogado(usuario, Autoridades.de(usuario));
    }

    private static BadCredentialsException falha(String login, String motivo) {
        log.info("Login recusado para '{}': {}.", paraLog(login), motivo);
        return new BadCredentialsException(SegurancaConst.MENSAGEM_FALHA);
    }

    private static RegraDeTentativas regra(int limite) {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(limite);
        regra.setJanela(SegurancaConst.JANELA_DE_FALHAS);
        regra.setMaximoDeEntradas(SegurancaConst.MAXIMO_DE_ENTRADAS);
        return regra;
    }

    private static String textoDe(Object valor) {
        if (valor == null) {
            return null;
        }
        return valor.toString();
    }

    private static String ipDe(Authentication pedido) {
        if (pedido.getDetails() instanceof WebAuthenticationDetails detalhes && detalhes.getRemoteAddress() != null) {
            return detalhes.getRemoteAddress();
        }
        return "";
    }

    static String paraLog(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = CARACTERE_DE_CONTROLE.matcher(texto).replaceAll("_");
        if (limpo.length() > LIMITE_NO_LOG) {
            return limpo.substring(0, LIMITE_NO_LOG) + "…";
        }
        return limpo;
    }
}
