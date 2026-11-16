package com.dramos.pits360.data.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Formato de placa SV compartido por el alta y la edicion del detalle. */
public class ValidacionPlacaTest {

    @Test
    public void placaConFormatoCorrectoEsValida() {
        assertTrue(ValidacionPlaca.esValida("P635720-2011"));
        assertTrue(ValidacionPlaca.esValida(" AB1234-2011 "));
    }

    @Test
    public void placaConFormatoIncorrectoNoEsValida() {
        assertFalse(ValidacionPlaca.esValida("P635-720"));
        assertFalse(ValidacionPlaca.esValida(""));
        assertFalse(ValidacionPlaca.esValida(null));
    }
}
