package br.com.ananias.lojabackoffice.produto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProdutoServiceTest {

    private final ProdutoService service = new ProdutoService();

    @Test
    void incluiAlteraEExclui() {
        Produto salvo = service.salvar(new Produto(null, "Webcam", new BigDecimal("199.90"), 3));
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam");

        salvo.setNome("Webcam HD");
        service.salvar(salvo);
        assertThat(service.listar()).extracting(Produto::getNome).contains("Webcam HD").doesNotContain("Webcam");

        service.excluir(salvo.getId());
        assertThat(service.listar()).extracting(Produto::getId).doesNotContain(salvo.getId());
    }
}
