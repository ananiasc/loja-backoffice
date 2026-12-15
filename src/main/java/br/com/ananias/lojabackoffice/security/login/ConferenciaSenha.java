package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.exception.SemVagaException;
import br.com.ananias.lojabackoffice.security.SegurancaConst;
import jakarta.annotation.PreDestroy;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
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
    private final Verificador verificador;
    private final ExecutorService calculo = criarCalculo();

    @FunctionalInterface
    interface Verificador {

        boolean confere(String senha, String hash);
    }

    public ConferenciaSenha() {
        this(new Semaphore(SegurancaConst.CONFERENCIAS_SIMULTANEAS, true));
    }

    ConferenciaSenha(Semaphore vagas) {
        this(vagas, BCrypt::checkpw);
    }

    ConferenciaSenha(Semaphore vagas, Verificador verificador) {
        this.vagas = vagas;
        this.verificador = verificador;
    }

    static String hashFicticio() {
        return HASHES_FICTICIOS[SegurancaConst.CUSTO_BCRYPT];
    }

    public boolean confere(String senha, String hash) {
        try (Vaga vaga = reservar()) {
            return vaga.confere(senha, hash);
        }
    }

    public Vaga reservar() {
        try {
            if (!vagas.tryAcquire(SegurancaConst.ESPERA_POR_VAGA.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new SemVagaException();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SemVagaException();
        }
        return new Vaga();
    }

    @PreDestroy
    void encerrar() {
        calculo.shutdownNow();
    }

    public final class Vaga implements AutoCloseable {

        private boolean liberada;

        private Vaga() {
        }

        public boolean confere(String senha, String hash) {
            return conferirIgualandoOTrabalho(senha, hash);
        }

        public boolean confereSemUsuario(String senha) {
            conferirIgualandoOTrabalho(senha, null);
            return false;
        }

        @Override
        public void close() {
            if (!liberada) {
                liberada = true;
                vagas.release();
            }
        }
    }

    private boolean conferirIgualandoOTrabalho(String senha, String hash) {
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
            throw new SemVagaException();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException causa) {
                throw causa;
            }
            throw new IllegalStateException(e.getCause());
        }
    }

    private static ExecutorService criarCalculo() {
        AtomicInteger sequencia = new AtomicInteger();
        ThreadPoolExecutor executor = new ThreadPoolExecutor(SegurancaConst.CONFERENCIAS_SIMULTANEAS,
                SegurancaConst.CONFERENCIAS_SIMULTANEAS, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(),
                tarefa -> {
                    Thread thread = new Thread(tarefa, "bcrypt-" + sequencia.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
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
        return custo < SegurancaConst.CUSTO_BCRYPT_MINIMO ? -1 : custo;
    }

    private static String senhaOuVazia(String senha) {
        return senha == null ? "" : senha;
    }

    private static String[] hashesFicticios() {
        String[] hashes = new String[SegurancaConst.CUSTO_BCRYPT + 1];
        for (int custo = SegurancaConst.CUSTO_BCRYPT_MINIMO; custo <= SegurancaConst.CUSTO_BCRYPT; custo++) {
            hashes[custo] = BCrypt.hashpw(SENHA_FICTICIA, BCrypt.gensalt(custo));
        }
        return hashes;
    }
}
