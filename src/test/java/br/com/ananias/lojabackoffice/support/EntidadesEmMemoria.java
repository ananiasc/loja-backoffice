package br.com.ananias.lojabackoffice.support;

import br.com.ananias.lojabackoffice.enums.TipoSecao;
import br.com.ananias.lojabackoffice.model.Categoria;
import br.com.ananias.lojabackoffice.model.Cliente;
import br.com.ananias.lojabackoffice.model.CodigoPermissao;
import br.com.ananias.lojabackoffice.model.Estilo;
import br.com.ananias.lojabackoffice.model.Perfil;
import br.com.ananias.lojabackoffice.model.Permissao;
import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.model.Secao;
import br.com.ananias.lojabackoffice.model.Usuario;
import br.com.ananias.lojabackoffice.security.Autoridades;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.springframework.beans.BeanUtils;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public final class EntidadesEmMemoria {

    public static final String SENHA = "Senha12345";
    public static final String HASH_DA_SENHA = "hash-da-senha";

    private static final AtomicLong IDS = new AtomicLong(1000);
    private static final Permissao GRUPO = permissao("GRUPO", null);
    private static final Map<String, Permissao> FOLHAS = folhas();

    private EntidadesEmMemoria() {
    }

    public static Perfil perfil(CodigoPermissao... codigos) {
        Perfil perfil = new Perfil();
        perfil.setNome("perfil-" + IDS.incrementAndGet());
        perfil.trocarPermissoes(Arrays.stream(codigos).map(codigo -> FOLHAS.get(codigo.name()))
                .collect(Collectors.toSet()));
        return comIdEVersao(perfil);
    }

    public static Perfil perfilAdministrador() {
        Perfil perfil = perfil();
        perfil.setNome("Administrador");
        perfil.setAdministrador(true);
        return perfil;
    }

    public static Usuario usuario(Perfil... perfis) {
        return usuario("u" + IDS.incrementAndGet(), perfis);
    }

    public static Usuario usuario(String login, Perfil... perfis) {
        Usuario usuario = new Usuario(login, "Nome " + login);
        usuario.trocarSenha(HASH_DA_SENHA);
        usuario.trocarPerfis(Set.of(perfis));
        return comIdEVersao(usuario);
    }

    public static Categoria categoria(String nome) {
        Categoria categoria = BeanUtils.instantiateClass(Categoria.class);
        categoria.setNome(nome);
        categoria.setSlug(nome.toLowerCase());
        return comIdEVersao(categoria);
    }

    public static Produto produto(Categoria categoria) {
        Produto produto = new Produto();
        produto.setNome("Produto " + IDS.incrementAndGet());
        produto.setDescricao("Descrição do produto");
        produto.setCategoria(categoria);
        produto.setPreco(new BigDecimal("100.00"));
        produto.setEstoque(10);
        return comIdEVersao(produto);
    }

    public static Secao secao(String titulo, TipoSecao tipo) {
        Secao secao = new Secao();
        secao.setTitulo(titulo);
        secao.setSlug(titulo.toLowerCase());
        secao.setTipo(tipo);
        secao.setOrdem(1);
        return comIdEVersao(secao);
    }

    public static Estilo estilo(String nome) {
        Estilo estilo = new Estilo();
        estilo.setNome(nome);
        estilo.setSlug(nome.toLowerCase());
        estilo.setOrdem(1);
        return comIdEVersao(estilo);
    }

    public static Cliente cliente(String nome, String email) {
        Cliente cliente = BeanUtils.instantiateClass(Cliente.class);
        ReflectionTestUtils.setField(cliente, "id", IDS.incrementAndGet());
        ReflectionTestUtils.setField(cliente, "nome", nome);
        ReflectionTestUtils.setField(cliente, "email", email);
        ReflectionTestUtils.setField(cliente, "criadoEm", Instant.parse("2026-12-15T13:30:00Z"));
        return cliente;
    }

    public static <T> T comIdEVersao(T entidade) {
        ReflectionTestUtils.setField(entidade, "id", IDS.incrementAndGet());
        ReflectionTestUtils.setField(entidade, "versao", 0L);
        return entidade;
    }

    public static <T> T naVersao(T entidade, long versao) {
        ReflectionTestUtils.setField(entidade, "versao", versao);
        return entidade;
    }

    public static UsuarioLogado comoUsuario(Usuario usuario) {
        UsuarioLogado logado = new UsuarioLogado(usuario, Autoridades.de(usuario));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(logado, null, logado.getAuthorities()));
        return logado;
    }

    public static void sair() {
        SecurityContextHolder.clearContext();
    }

    public static List<Permissao> todasAsPermissoes() {
        List<Permissao> todas = new ArrayList<>(FOLHAS.values());
        todas.add(GRUPO);
        return todas;
    }

    public static List<Permissao> permissoesDe(Collection<String> codigos) {
        return codigos.stream().filter(FOLHAS::containsKey).map(FOLHAS::get).toList();
    }

    private static Map<String, Permissao> folhas() {
        Map<String, Permissao> folhas = new LinkedHashMap<>();
        for (CodigoPermissao codigo : CodigoPermissao.values()) {
            folhas.put(codigo.name(), permissao(codigo.name(), GRUPO));
        }
        return folhas;
    }

    private static Permissao permissao(String codigo, Permissao pai) {
        Permissao permissao = BeanUtils.instantiateClass(Permissao.class);
        ReflectionTestUtils.setField(permissao, "id", IDS.incrementAndGet());
        ReflectionTestUtils.setField(permissao, "codigo", codigo);
        ReflectionTestUtils.setField(permissao, "nome", codigo);
        ReflectionTestUtils.setField(permissao, "pai", pai);
        ReflectionTestUtils.setField(permissao, "ordem", IDS.intValue());
        return permissao;
    }
}
