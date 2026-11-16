package com.dramos.pits360.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Cache de url de adjunto: un id cuesta un GET aunque el vehiculo no tenga foto. */
public class AdjuntoUrlCacheTest {

    @Test
    public void urlConocida_seDevuelveSinPedir() {
        AdjuntoUrlCache cache = new AdjuntoUrlCache();
        assertTrue(cache.empezar("v1"));
        cache.recordar("v1", "https://cloudinary/v1.jpg");

        assertEquals("https://cloudinary/v1.jpg", cache.url("v1"));
        assertFalse(cache.sinFoto("v1"));
        // `recordar` libera el id en vuelo.
        assertTrue(cache.empezar("v1"));
    }

    @Test
    public void sinAdjuntoConfirmado_noSeVuelveAPedir() {
        AdjuntoUrlCache cache = new AdjuntoUrlCache();
        assertTrue(cache.empezar("v2"));
        cache.recordar("v2", "");

        assertNull(cache.url("v2"));
        assertTrue(cache.sinFoto("v2"));
        // El caller consulta sinFoto antes de empezar: no hay segundo GET.
    }

    @Test
    public void falloDeRed_noSeCacheaYliberaElId() {
        AdjuntoUrlCache cache = new AdjuntoUrlCache();
        assertTrue(cache.empezar("v3"));
        assertFalse("mientras esta en vuelo no se puede empezar", cache.empezar("v3"));

        cache.recordar("v3", null);
        assertTrue("tras el fallo se puede reintentar", cache.empezar("v3"));
        assertFalse(cache.sinFoto("v3"));
    }

    @Test
    public void invalidar_olvidaUrlYSinFoto() {
        AdjuntoUrlCache cache = new AdjuntoUrlCache();
        cache.empezar("v4");
        cache.recordar("v4", "");
        assertTrue(cache.sinFoto("v4"));

        cache.invalidar("v4");
        assertFalse(cache.sinFoto("v4"));
        assertTrue(cache.empezar("v4"));
    }
}
