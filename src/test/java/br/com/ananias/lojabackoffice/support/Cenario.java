package br.com.ananias.lojabackoffice.support;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.repository.PerfilRepository;
import br.com.ananias.lojabackoffice.repository.UsuarioRepository;
import br.com.ananias.lojabackoffice.security.Autoridades;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import br.com.ananias.lojabackoffice.service.CatalogoDePermissoes;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@TestComponent
public class Cenario {

    public static final String SENHA = "Senha12345";

    private final PerfilRepository perfis;
    private final UsuarioRepository usuarios;
    private final CatalogoDePermissoes catalogo;
    private final PasswordEncoder codificador;
    private final TransactionTemplate transacao;

    public Cenario(PerfilRepository perfis, UsuarioRepository usuarios, CatalogoDePermissoes catalogo,
                   PasswordEncoder codificador, TransactionTemplate transacao) {
        this.perfis = perfis;
        this.usuarios = usuarios;
        this.catalogo = catalogo;
        this.codificador = codificador;
        this.transacao = transacao;
    }

    public static String unico(String prefixo) {
        return prefixo + UUID.randomUUID().toString().substring(0, 8);
    }

    public Perfil perfil(CodigoPermissao... codigos) {
        return transacao.execute(estado -> {
            Perfil perfil = new Perfil();
            perfil.setNome(unico("perfil-"));
            perfil.trocarPermissoes(catalogo.folhas(Arrays.stream(codigos).map(Enum::name)
                    .collect(Collectors.toSet())));
            return perfis.save(perfil);
        });
    }

    public Perfil perfilChamado(String nome, CodigoPermissao... codigos) {
        return transacao.execute(estado -> {
            Perfil perfil = new Perfil();
            perfil.setNome(nome);
            perfil.trocarPermissoes(catalogo.folhas(Arrays.stream(codigos).map(Enum::name)
                    .collect(Collectors.toSet())));
            return perfis.save(perfil);
        });
    }

    public Perfil perfilInativo() {
        return transacao.execute(estado -> {
            Perfil perfil = new Perfil();
            perfil.setNome(unico("inativo-"));
            perfil.setAtivo(false);
            perfil.trocarPermissoes(catalogo.folhas(Set.of(CodigoPermissao.INICIO_VISUALIZAR.name())));
            return perfis.save(perfil);
        });
    }

    public Perfil perfilAdministrador() {
        return perfis.findFirstByAdministradorTrueOrderById().orElseThrow();
    }

    public Usuario usuario(Perfil... perfisDoUsuario) {
        return usuario(unico("u"), perfisDoUsuario);
    }

    public Usuario inativar(Usuario usuario) {
        return transacao.execute(estado -> {
            Usuario carregado = usuarios.findById(usuario.getId()).orElseThrow();
            carregado.setAtivo(false);
            return usuarios.save(carregado);
        });
    }

    public Usuario usuario(String login, Perfil... perfisDoUsuario) {
        return transacao.execute(estado -> {
            Usuario usuario = new Usuario(login, "Nome " + login);
            usuario.trocarSenha(codificador.encode(SENHA));
            usuario.trocarPerfis(Set.of(perfisDoUsuario));
            return usuarios.save(usuario);
        });
    }

    public UsuarioLogado comoUsuario(Usuario usuario) {
        Usuario carregado = usuarios.buscarComPermissoes(usuario.getId()).orElseThrow();
        UsuarioLogado logado = new UsuarioLogado(carregado, Autoridades.de(carregado));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(logado, null, logado.getAuthorities()));
        return logado;
    }

    public UsuarioLogado comoAdministrador() {
        return comoUsuario(usuarios.findByLogin(TesteDeIntegracao.ADMIN).orElseThrow());
    }

    public void trocarPerfis(Usuario usuario, Perfil perfil) {
        transacao.executeWithoutResult(estado -> {
            Usuario carregado = usuarios.findById(usuario.getId()).orElseThrow();
            carregado.trocarPerfis(Set.of(perfil));
        });
    }

    public void renomear(Usuario usuario, String nome) {
        transacao.executeWithoutResult(estado -> usuarios.findById(usuario.getId()).orElseThrow().setNome(nome));
    }

    public void tornarAdministrador(Perfil perfil) {
        transacao.executeWithoutResult(estado -> perfis.findById(perfil.getId()).orElseThrow().setAdministrador(true));
    }

    public Perfil recarregar(Perfil perfil) {
        return transacao.execute(estado -> perfis.findById(perfil.getId()).orElseThrow());
    }

    public boolean existeUsuario(String login) {
        return transacao.execute(estado -> usuarios.existsByLogin(login));
    }

    public boolean existePerfil(Long id) {
        return transacao.execute(estado -> perfis.existsById(id));
    }

    public Usuario recarregar(Usuario usuario) {
        return transacao.execute(estado -> {
            Usuario carregado = usuarios.buscarComPermissoes(usuario.getId()).orElseThrow();
            carregado.getPerfis().forEach(perfil -> perfil.getPermissoes().size());
            return carregado;
        });
    }
}
