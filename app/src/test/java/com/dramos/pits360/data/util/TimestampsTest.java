package com.dramos.pits360.data.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Vigencia de la cache: 60 s, y una marca futura (reloj atras) no vale. */
public class TimestampsTest {

    private static final long VIGENCIA = Timestamps.VIGENCIA_MS;

    @Test
    public void marcaRecienteEsVigente() {
        long ahora = 1_000_000L;
        assertTrue(Timestamps.vigente(ahora - 1L, ahora));
        assertTrue(Timestamps.vigente(ahora - (VIGENCIA - 1L), ahora));
    }

    @Test
    public void marcaVencidaNoEsVigente() {
        long ahora = 1_000_000L;
        assertFalse(Timestamps.vigente(ahora - VIGENCIA, ahora));
        assertFalse(Timestamps.vigente(ahora - (VIGENCIA + 1L), ahora));
    }

    @Test
    public void sinMarcaOMarcaFuturaNoEsVigente() {
        long ahora = 1_000_000L;
        assertFalse(Timestamps.vigente(0L, ahora));
        assertFalse(Timestamps.vigente(ahora + 5_000L, ahora));
    }
}
