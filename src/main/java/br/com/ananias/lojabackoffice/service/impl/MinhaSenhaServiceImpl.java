package br.com.ananias.lojabackoffice.service.impl;

import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;
import br.com.ananias.lojabackoffice.dto.TrocaDeSenhaForm;
import br.com.ananias.lojabackoffice.exception.NegocioException;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.RegraDeSenha;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import br.com.ananias.lojabackoffice.security.login.ConferenciaSenha;
import br.com.ananias.lojabackoffice.service.LimiteDeTentativasService;
import br.com.ananias.lojabackoffice.service.MinhaSenhaService;
import br.com.ananias.lojabackoffice.service.UsuarioLogadoService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MinhaSenhaServiceImpl implements MinhaSenhaService {

    private final UsuarioRepository usuarios;
    private final ConferenciaSenha conferencia;
    private final PasswordEncoder codificador;
    private final Acesso acesso;
    private final UsuarioLogadoService sessoes;
    private final LimiteDeTentativasService limites;

    @Transactional
    @Override
    public void alterar(TrocaDeSenhaForm troca) {
        Long id = acesso.exigirUsuario().getId();
        ReservaDeTentativa reserva = limites.reservarTrocaDeSenha(id).orElse(null);
        if (reserva == null) {
            throw new NegocioException(SegurancaConst.MENSAGEM_TROCA_BLOQUEADA);
        }
        Usuario usuario = usuarios.findById(id).orElseThrow(() -> new NegocioException("Usuário não encontrado."));

        boolean confere;
        try {
            confere = conferencia.confere(troca.getAtual(), usuario.getSenha());
        } catch (AuthenticationServiceException e) {
            limites.devolverTrocaDeSenha(reserva);
            throw new NegocioException(SegurancaConst.MENSAGEM_OCUPADO);
        }
        if (!confere) {
            throw new NegocioException("A senha atual não confere.");
        }
        limites.limparTrocaDeSenha(id);

        RegraDeSenha.conferir(troca.getNova(), troca.getConfirmacao());
        if (conferencia.confere(troca.getNova(), usuario.getSenha())) {
            throw new NegocioException("A nova senha deve ser diferente da atual.");
        }
        usuario.trocarSenha(codificador.encode(troca.getNova()));
        usuarios.flush();
        sessoes.encerrarDoUsuarioAoConfirmar(id);
    }
}
