package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.model.Produto;
import br.com.ananias.lojabackoffice.security.Acesso;
import br.com.ananias.lojabackoffice.security.UsuarioLogado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProdutoServiceTest {

    private final ProdutoService service = new ProdutoService(new Acesso());

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void incluiAlteraEExcluiComAsPermissoes() {
        entrarCom("ROLE_PRODUTO_INCLUIR", "ROLE_PRODUTO_ALTERAR", "ROLE_PRODUTO_EXCLUIR");
        Produto salvo = service.salvar(new Produto(null, "Webcam", new BigDecimal("199.90"), 3));
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam");

        salvo.setNome("Webcam HD");
        service.salvar(salvo);
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam HD").doesNotContain("Webcam");

        service.excluir(salvo.getId());
        assertThat(service.listar()).extracting(Produto::getId).doesNotContain(salvo.getId());
    }

    @Test
    void recusaNoServidorQuemNaoTemAPermissao() {
        entrarCom("ROLE_PRODUTO_VISUALIZAR", "ROLE_PRODUTO_INCLUIR");
        Produto existente = service.listar().getFirst();

        assertThatThrownBy(() -> service.salvar(existente)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(service.listar()).hasSize(3);
    }

    private static void entrarCom(String... autoridades) {
        UsuarioLogado usuario = new UsuarioLogado(1L, "teste", "Teste", AuthorityUtils.createAuthorityList(autoridades));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities()));
    }
}
