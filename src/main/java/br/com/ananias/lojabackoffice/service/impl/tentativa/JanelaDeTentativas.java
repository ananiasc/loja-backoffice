package br.com.ananias.lojabackoffice.service.impl.tentativa;

import br.com.ananias.lojabackoffice.dto.RegraDeTentativas;
import br.com.ananias.lojabackoffice.dto.ReservaDeTentativa;

import java.time.Clock;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Optional;

public class JanelaDeTentativas<C> {

    private final RegraDeTentativas regra;
    private final Clock relogio;
    private final LinkedHashMap<C, Tentativas> entradas = new LinkedHashMap<>(16, 0.75f, true);

    public JanelaDeTentativas(RegraDeTentativas regra, Clock relogio) {
        this.regra = regra;
        this.relogio = relogio;
    }

    public synchronized Optional<ReservaDeTentativa> reservar(C chave) {
        Instant agora = relogio.instant();
        Instant inicioDaJanela = agora.minus(regra.getJanela());
        removerExpiradas(inicioDaJanela);

        Tentativas tentativas = entradas.computeIfAbsent(chave, nova -> new Tentativas());
        tentativas.registrarAcesso(agora);
        tentativas.descartarAte(inicioDaJanela);
        if (tentativas.quantidade() >= regra.getLimite()) {
            return Optional.empty();
        }
        ReservaDeTentativa reserva = new ReservaDeTentativa(chave, agora);
        tentativas.adicionar(reserva);
        removerExcedente();
        return Optional.of(reserva);
    }

    public synchronized void devolver(ReservaDeTentativa reserva) {
        Tentativas tentativas = entradas.get(reserva.getChave());
        if (tentativas != null) {
            tentativas.remover(reserva);
        }
    }

    public synchronized void limpar(C chave) {
        entradas.remove(chave);
    }

    public synchronized int quantidadeDeEntradas() {
        return entradas.size();
    }

    private void removerExpiradas(Instant inicioDaJanela) {
        Iterator<Tentativas> maisAntigas = entradas.values().iterator();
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
