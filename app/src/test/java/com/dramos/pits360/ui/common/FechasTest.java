package com.dramos.pits360.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FechasTest {

    @Test
    public void formatearHora_pasaA12hSinSegundos() {
        assertEquals("8:00 AM", Fechas.formatearHora("08:00:00"));
        assertEquals("5:00 PM", Fechas.formatearHora("17:00"));
        assertEquals("12:00 PM", Fechas.formatearHora("12:00"));
        assertEquals("12:30 AM", Fechas.formatearHora("00:30"));
    }

    @Test
    public void formatearHora_invalidoDevuelveOriginal() {
        assertEquals("", Fechas.formatearHora(null));
        assertEquals("—", Fechas.formatearHora("—"));
        assertEquals("25:00", Fechas.formatearHora("25:00"));
    }

    @Test
    public void formatearFecha_diaYMesCorto() {
        assertEquals("24 nov", Fechas.formatearFecha("2026-11-24"));
        assertEquals("", Fechas.formatearFecha(null));
    }

    @Test
    public void formatearFechaHora_espacioYFormatoIso() {
        assertEquals("23/11/2026 · 19:46", Fechas.formatearFechaHora("2026-11-23 19:46"));
        assertEquals("23/11/2026 · 19:46", Fechas.formatearFechaHora("2026-11-23T19:46"));
        assertEquals("23/11/2026 · 09:05", Fechas.formatearFechaHora("2026-11-23T09:05:00"));
    }

    @Test
    public void formatearFechaHora_invalidoDevuelveOriginal() {
        assertEquals("", Fechas.formatearFechaHora(null));
        assertEquals("—", Fechas.formatearFechaHora("—"));
        assertEquals("ayer", Fechas.formatearFechaHora("ayer"));
    }
}
