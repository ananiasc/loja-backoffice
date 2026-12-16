package br.com.ananias.lojabackoffice.listener;

import br.com.ananias.lojabackoffice.event.ImagemTrocada;
import br.com.ananias.lojabackoffice.repository.EstiloRepository;
import br.com.ananias.lojabackoffice.repository.ProdutoRepository;
import br.com.ananias.lojabackoffice.service.ImagemService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImagemListener {

    private final ProdutoRepository produtos;
    private final EstiloRepository estilos;
    private final ImagemService imagens;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoCommit(ImagemTrocada evento) {
        String antiga = evento.antiga();
        if (antiga == null) {
            return;
        }
        if (emUso(antiga)) {
            log.info("Imagem {} mantida no armazenamento: um produto ou estilo ainda a usa.", antiga);
            return;
        }
        apagar(antiga);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void aoRollback(ImagemTrocada evento) {
        if (evento.nova() == null) {
            return;
        }
        apagar(evento.nova());
    }

    private boolean emUso(String nome) {
        String sufixo = "/" + nome;
        return produtos.existsByImagemUrlEndingWith(sufixo) || estilos.existsByImagemUrlEndingWith(sufixo);
    }

    private void apagar(String nome) {
        try {
            imagens.apagar(nome);
        } catch (RuntimeException erro) {
            log.warn("Falha ao apagar a imagem {} do armazenamento: {}", nome, erro.getMessage());
        }
    }
}
