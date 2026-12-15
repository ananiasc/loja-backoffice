package br.com.ananias.lojabackoffice.service;

import br.com.ananias.lojabackoffice.exception.NegocioException;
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
        entrarCom("ROLE_PRODUTO_VISUALIZAR", "ROLE_PRODUTO_INCLUIR", "ROLE_PRODUTO_ALTERAR", "ROLE_PRODUTO_EXCLUIR");
        Produto novo = service.paraIncluir();
        novo.setNome("Webcam");
        novo.setPreco(new BigDecimal("199.90"));
        novo.setQuantidade(3);
        Produto salvo = service.incluir(novo);
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam");

        Produto alteracao = service.paraAlterar(salvo.getId());
        alteracao.setNome("Webcam HD");
        service.alterar(alteracao);
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam HD").doesNotContain("Webcam");

        service.excluir(salvo.getId());
        assertThat(service.listar()).extracting(Produto::getId).doesNotContain(salvo.getId());
    }

    @Test
    void recusaNoServidorQuemNaoTemAPermissao() {
        entrarCom("ROLE_PRODUTO_VISUALIZAR", "ROLE_PRODUTO_INCLUIR");
        Produto existente = service.listar().getFirst();

        assertThatThrownBy(() -> service.paraAlterar(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.alterar(existente)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.excluir(existente.getId())).isInstanceOf(AccessDeniedException.class);
        assertThat(service.listar()).hasSize(3);
    }

    @Test
    void incluirIgnoraOIdVindoDeForaEAlterarExigeRegistroExistente() {
        entrarCom("ROLE_PRODUTO_VISUALIZAR", "ROLE_PRODUTO_INCLUIR", "ROLE_PRODUTO_ALTERAR");
        Produto existente = service.listar().getFirst();
        Produto forjado = service.paraIncluir();
        forjado.setId(existente.getId());
        forjado.setNome("Forjado");
        forjado.setPreco(BigDecimal.ONE);
        forjado.setQuantidade(1);

        Produto incluido = service.incluir(forjado);
        assertThat(incluido.getId()).isNotEqualTo(existente.getId());
        assertThat(service.detalhar(existente.getId()).getNome()).isEqualTo(existente.getNome());

        Produto inexistente = service.paraIncluir();
        inexistente.setId(9_999L);
        inexistente.setNome("Fantasma");
        assertThatThrownBy(() -> service.alterar(inexistente)).isInstanceOf(NegocioException.class);
    }

    private static void entrarCom(String... autoridades) {
        UsuarioLogado usuario = new UsuarioLogado(1L, "teste", "Teste", AuthorityUtils.createAuthorityList(autoridades));
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities()));
    }
}
