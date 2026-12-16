package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.annotation.PreDestroy;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ConferenciaSenha {

    private static final Pattern CUSTO_DO_HASH = Pattern.compile("^\\$2[abxy]?\\$(\\d{2})\\$.{53}$");
    private static final String SENHA_FICTICIA = "loja-backoffice-sem-usuario";
    private static final String[] HASHES_FICTICIOS = hashesFicticios();

    private final Semaphore vagas;
    private final VerificadorDeSenha verificador;
    private final ExecutorService calculo = criarCalculo();

    public ConferenciaSenha() {
        this(new Semaphore(SegurancaConst.CONFERENCIAS_SIMULTANEAS, true));
    }

    ConferenciaSenha(Semaphore vagas) {
        this(vagas, BCrypt::checkpw);
    }

    ConferenciaSenha(Semaphore vagas, VerificadorDeSenha verificador) {
        this.vagas = vagas;
        this.verificador = verificador;
    }

    static String hashFicticio() {
        return HASHES_FICTICIOS[SegurancaConst.CUSTO_BCRYPT];
    }

    public boolean confere(String senha, String hash) {
        try (VagaDeConferencia vaga = reservar()) {
            return vaga.confere(senha, hash);
        }
    }

    public VagaDeConferencia reservar() {
        try {
            if (!vagas.tryAcquire(SegurancaConst.ESPERA_POR_VAGA.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new AuthenticationServiceException(SegurancaConst.MENSAGEM_FALHA);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthenticationServiceException(SegurancaConst.MENSAGEM_FALHA);
        }
        return new VagaDeConferencia(this);
    }

    @PreDestroy
    void encerrar() {
        calculo.shutdownNow();
    }

    void liberarVaga() {
        vagas.release();
    }

    boolean conferirIgualandoOTrabalho(String senha, String hash) {
        int custo = custoDe(hash);
        if (custo < 0) {
            calcular(senhaOuVazia(senha), hashFicticio());
            return false;
        }
        boolean confere = conferirReal(senha, hash);
        for (int nivel = custo; nivel < SegurancaConst.CUSTO_BCRYPT; nivel++) {
            calcular(SENHA_FICTICIA, HASHES_FICTICIOS[nivel]);
        }
        return confere;
    }

    private boolean conferirReal(String senha, String hash) {
        try {
            return calcular(senhaOuVazia(senha), hash) && senha != null;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean calcular(String senha, String hash) {
        try {
            return calculo.submit(() -> verificador.confere(senha, hash)).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AuthenticationServiceException(SegurancaConst.MENSAGEM_FALHA);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw new AuthenticationServiceException(SegurancaConst.MENSAGEM_FALHA);
        }
    }

    private static ExecutorService criarCalculo() {
        AtomicInteger sequencia = new AtomicInteger();
        ThreadPoolExecutor executor = (ThreadPoolExecutor) Executors.newFixedThreadPool(
                SegurancaConst.CONFERENCIAS_SIMULTANEAS, tarefa -> {
                    Thread thread = new Thread(tarefa, "bcrypt-" + sequencia.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
        executor.setKeepAliveTime(30, TimeUnit.SECONDS);
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    private static int custoDe(String hash) {
        if (hash == null) {
            return -1;
        }
        Matcher encontrado = CUSTO_DO_HASH.matcher(hash);
        if (!encontrado.matches()) {
            return -1;
        }
        int custo = Integer.parseInt(encontrado.group(1));
        if (custo < SegurancaConst.CUSTO_BCRYPT_MINIMO) {
            return -1;
        }
        return custo;
    }

    private static String senhaOuVazia(String senha) {
        if (senha == null) {
            return "";
        }
        return senha;
    }

    private static String[] hashesFicticios() {
        String[] hashes = new String[SegurancaConst.CUSTO_BCRYPT + 1];
        for (int custo = SegurancaConst.CUSTO_BCRYPT_MINIMO; custo <= SegurancaConst.CUSTO_BCRYPT; custo++) {
            hashes[custo] = BCrypt.hashpw(SENHA_FICTICIA, BCrypt.gensalt(custo));
        }
        return hashes;
    }
}
