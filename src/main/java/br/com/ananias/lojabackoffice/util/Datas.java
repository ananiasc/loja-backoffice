package br.com.ananias.lojabackoffice.util;

import java.time.Instant;
import java.util.Date;

public final class Datas {

    private Datas() {
    }

    public static Date paraDate(Instant instante) {
        if (instante == null) {
            return null;
        }
        return Date.from(instante);
    }
}
