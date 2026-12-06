package br.edu.cesar.filafood.dominio.retirada;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Relógio que os cenários avançam à mão. */
class RelogioAjustavel extends Clock {

    private Instant agora;

    RelogioAjustavel(Instant inicial) {
        this.agora = inicial;
    }

    void avancarMinutos(long minutos) {
        agora = agora.plusSeconds(minutos * 60);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return agora;
    }
}
