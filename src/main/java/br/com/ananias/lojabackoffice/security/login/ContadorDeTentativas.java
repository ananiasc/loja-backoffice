package br.com.ananias.lojabackoffice.security.login;


import java.time.Clock;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Optional;

public class ContadorDeTentativas<C> {

    private final RegraDeTentativas regra;
    private final Clock relogio;
    private final LinkedHashMap<C, TentativasDaChave> entradas = new LinkedHashMap<>(16, 0.75f, true);

    public ContadorDeTentativas(RegraDeTentativas regra, Clock relogio) {
        this.regra = regra;
        this.relogio = relogio;
    }

    public synchronized Optional<ReservaDeTentativa> reservar(C chave) {
        Instant agora = relogio.instant();
        Instant inicioDaJanela = agora.minus(regra.getJanela());
        removerExpiradas(inicioDaJanela);

        TentativasDaChave tentativas = entradas.computeIfAbsent(chave, nova -> new TentativasDaChave(this));
        tentativas.acessarEm(agora);
        tentativas.descartarAte(inicioDaJanela);
        if (tentativas.quantidade() >= regra.getLimite()) {
            return Optional.empty();
        }
        ReservaDeTentativa reserva = new ReservaDeTentativa(tentativas, agora);
        tentativas.adicionar(reserva);
        removerExcedente();
        return Optional.of(reserva);
    }

    public synchronized boolean bloqueado(C chave) {
        TentativasDaChave tentativas = entradas.get(chave);
        if (tentativas == null) {
            return false;
        }
        tentativas.descartarAte(relogio.instant().minus(regra.getJanela()));
        return tentativas.quantidade() >= regra.getLimite();
    }

    public synchronized void limpar(C chave) {
        entradas.remove(chave);
    }

    synchronized int quantidadeDeEntradas() {
        return entradas.size();
    }

    private void removerExpiradas(Instant inicioDaJanela) {
        Iterator<TentativasDaChave> maisAntigas = entradas.values().iterator();
        while (maisAntigas.hasNext() && !maisAntigas.next().getUltimoAcesso().isAfter(inicioDaJanela)) {
            maisAntigas.remove();
        }
    }

    private void removerExcedente() {
        if (entradas.size() > regra.getMaximoDeEntradas()) {
            entradas.pollFirstEntry();
        }
    }
}
