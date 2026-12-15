package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.login.ConferenciaSenha;
import br.com.ananias.lojabackoffice.security.login.ContadorDeTentativas;
import br.com.ananias.lojabackoffice.exception.LimiteAtingidoException;
import br.com.ananias.lojabackoffice.exception.SemVagaException;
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
    private final SessoesService sessoes;
    private final ContadorDeTentativas<Long> falhas;

    public MinhaSenhaService(UsuarioRepository usuarios, ConferenciaSenha conferencia, PasswordEncoder codificador,
                             Acesso acesso, SessoesService sessoes, Clock relogio) {
        this.usuarios = usuarios;
        this.conferencia = conferencia;
        this.codificador = codificador;
        this.acesso = acesso;
        this.sessoes = sessoes;
        this.falhas = new ContadorDeTentativas<>(SegurancaConst.FALHAS_NA_TROCA_DE_SENHA,
                SegurancaConst.BLOQUEIO_DA_TROCA_DE_SENHA, SegurancaConst.MAXIMO_DE_ENTRADAS, relogio);
    }

    @Transactional
    public void alterar(String atual, String nova, String confirmacao) {
        Long id = acesso.exigirUsuario().getId();
        ContadorDeTentativas<Long>.Reserva reserva;
        try {
            reserva = falhas.reservar(id);
        } catch (LimiteAtingidoException e) {
            throw new NegocioException(SegurancaConst.MENSAGEM_TROCA_BLOQUEADA);
        }
        Usuario usuario = usuarios.findById(id).orElseThrow(() -> new NegocioException("Usuário não encontrado."));

        boolean confere;
        try {
            confere = conferencia.confere(atual, usuario.getSenha());
        } catch (SemVagaException e) {
            reserva.devolver();
            throw new NegocioException(SegurancaConst.MENSAGEM_OCUPADO);
        }
        if (!confere) {
            throw new NegocioException("A senha atual não confere.");
        }
        falhas.limpar(id);

        RegraDeSenha.conferir(nova, confirmacao);
        if (conferencia.confere(nova, usuario.getSenha())) {
            throw new NegocioException("A nova senha deve ser diferente da atual.");
        }
        usuario.trocarSenha(codificador.encode(nova));
        usuarios.flush();
        sessoes.encerrarDoUsuarioAoConfirmar(id);
    }
}
