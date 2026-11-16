package com.dramos.pits360.ui.cliente;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;

public class ReservaPaso2FragmentTest {

    private static Calendar dia(int anio, int mes0, int dia) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(anio, mes0, dia);
        return cal;
    }

    @Test
    public void diaHabilitado_hoySi() {
        Calendar hoy = dia(2026, Calendar.JUNE, 15);
        assertTrue(ReservaPaso2Fragment.diaHabilitado(2026, Calendar.JUNE, 15, hoy));
    }

    @Test
    public void diaHabilitado_ayerNo() {
        Calendar hoy = dia(2026, Calendar.JUNE, 15);
        assertFalse(ReservaPaso2Fragment.diaHabilitado(2026, Calendar.JUNE, 14, hoy));
    }

    @Test
    public void diaHabilitado_mananaSiYCambioDeMesTambien() {
        Calendar hoy = dia(2026, Calendar.JUNE, 30);
        assertTrue(ReservaPaso2Fragment.diaHabilitado(2026, Calendar.JULY, 1, hoy));
        assertFalse(ReservaPaso2Fragment.diaHabilitado(2026, Calendar.MAY, 31, hoy));
    }
}
