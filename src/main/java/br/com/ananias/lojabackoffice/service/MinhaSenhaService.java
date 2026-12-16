package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.dto.TrocaDeSenhaForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.login.ConferenciaSenha;
import br.com.ananias.lojabackoffice.security.login.ContadorDeTentativas;
import br.com.ananias.lojabackoffice.security.login.RegraDeTentativas;
import br.com.ananias.lojabackoffice.security.login.ReservaDeTentativa;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class MinhaSenhaService {

    private final UsuarioRepository usuarios;
    private final ConferenciaSenha conferencia;
    private final PasswordEncoder codificador;
    private final Acesso acesso;
    private final UsuarioLogadoService sessoes;
    private final ContadorDeTentativas<Long> falhas;

    public MinhaSenhaService(UsuarioRepository usuarios, ConferenciaSenha conferencia, PasswordEncoder codificador,
                             Acesso acesso, UsuarioLogadoService sessoes, Clock relogio) {
        this.usuarios = usuarios;
        this.conferencia = conferencia;
        this.codificador = codificador;
        this.acesso = acesso;
        this.sessoes = sessoes;
        this.falhas = new ContadorDeTentativas<>(regraDeFalhas(), relogio);
    }

    private static RegraDeTentativas regraDeFalhas() {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(SegurancaConst.FALHAS_NA_TROCA_DE_SENHA);
        regra.setJanela(SegurancaConst.BLOQUEIO_DA_TROCA_DE_SENHA);
        regra.setMaximoDeEntradas(SegurancaConst.MAXIMO_DE_ENTRADAS);
        return regra;
    }

    @Transactional
    public void alterar(TrocaDeSenhaForm troca) {
        Long id = acesso.exigirUsuario().getId();
        ReservaDeTentativa reserva = falhas.reservar(id).orElse(null);
        if (reserva == null) {
            throw new NegocioException(SegurancaConst.MENSAGEM_TROCA_BLOQUEADA);
        }
        Usuario usuario = usuarios.findById(id).orElseThrow(() -> new NegocioException("Usuário não encontrado."));

        boolean confere;
        try {
            confere = conferencia.confere(troca.getAtual(), usuario.getSenha());
        } catch (AuthenticationServiceException e) {
            reserva.devolver();
            throw new NegocioException(SegurancaConst.MENSAGEM_OCUPADO);
        }
        if (!confere) {
            throw new NegocioException("A senha atual não confere.");
        }
        falhas.limpar(id);

        RegraDeSenha.conferir(troca.getNova(), troca.getConfirmacao());
        if (conferencia.confere(troca.getNova(), usuario.getSenha())) {
            throw new NegocioException("A nova senha deve ser diferente da atual.");
        }
        usuario.trocarSenha(codificador.encode(troca.getNova()));
        usuarios.flush();
        sessoes.encerrarDoUsuarioAoConfirmar(id);
    }
}
