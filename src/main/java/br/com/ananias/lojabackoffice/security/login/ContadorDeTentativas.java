package br.com.ananias.lojabackoffice.security.login;

import br.com.ananias.lojabackoffice.exception.LimiteAtingidoException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;

public class ContadorDeTentativas<C> {

    private final int limite;
    private final Duration janela;
    private final int maximoDeEntradas;
    private final Clock relogio;
    private final LinkedHashMap<C, Tentativas> entradas = new LinkedHashMap<>(16, 0.75f, true);

    public ContadorDeTentativas(int limite, Duration janela, int maximoDeEntradas, Clock relogio) {
        this.limite = limite;
        this.janela = janela;
        this.maximoDeEntradas = maximoDeEntradas;
        this.relogio = relogio;
    }

    public synchronized Reserva reservar(C chave) {
        Instant agora = relogio.instant();
        Instant inicioDaJanela = agora.minus(janela);
        removerExpiradas(inicioDaJanela);

        Tentativas tentativas = entradas.computeIfAbsent(chave, nova -> new Tentativas());
        tentativas.ultimoAcesso = agora;
        tentativas.descartarAte(inicioDaJanela);
        if (tentativas.reservas.size() >= limite) {
            throw new LimiteAtingidoException(Duration.between(inicioDaJanela, tentativas.reservas.getFirst().momento));
        }
        Reserva reserva = new Reserva(tentativas, agora);
        tentativas.reservas.addLast(reserva);
        removerExcedente();
        return reserva;
    }

    public synchronized boolean bloqueado(C chave) {
        Tentativas tentativas = entradas.get(chave);
        if (tentativas == null) {
            return false;
        }
        tentativas.descartarAte(relogio.instant().minus(janela));
        return tentativas.reservas.size() >= limite;
    }

    public synchronized void limpar(C chave) {
        entradas.remove(chave);
    }

    synchronized int quantidadeDeEntradas() {
        return entradas.size();
    }

    private void removerExpiradas(Instant inicioDaJanela) {
        Iterator<Tentativas> maisAntigas = entradas.values().iterator();
        while (maisAntigas.hasNext() && !maisAntigas.next().ultimoAcesso.isAfter(inicioDaJanela)) {
            maisAntigas.remove();
        }
    }

    private void removerExcedente() {
        if (entradas.size() > maximoDeEntradas) {
            entradas.pollFirstEntry();
        }
    }

    private synchronized void devolver(Reserva reserva) {
        reserva.origem.reservas.remove(reserva);
    }

    private final class Tentativas {

        private final Deque<Reserva> reservas = new ArrayDeque<>();
        private Instant ultimoAcesso;

        private void descartarAte(Instant inicioDaJanela) {
            while (!reservas.isEmpty() && !reservas.getFirst().momento.isAfter(inicioDaJanela)) {
                reservas.removeFirst();
            }
        }
    }

    public final class Reserva {

        private final Tentativas origem;
        private final Instant momento;

        private Reserva(Tentativas origem, Instant momento) {
            this.origem = origem;
            this.momento = momento;
        }

        public void devolver() {
            ContadorDeTentativas.this.devolver(this);
        }
    }
}
