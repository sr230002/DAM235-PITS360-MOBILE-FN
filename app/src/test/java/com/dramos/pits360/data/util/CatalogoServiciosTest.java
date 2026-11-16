package com.dramos.pits360.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Normalizacion del catalogo fijo de categorias de servicio. */
public class CatalogoServiciosTest {

    @Test
    public void textoDelCatalogoVuelveCanonico() {
        assertEquals("Frenos", CatalogoServicios.normalizar("frenos"));
        assertEquals("Aire acondicionado", CatalogoServicios.normalizar("  AIRE ACONDICIONADO "));
    }

    @Test
    public void categoriaViejaSeConservaSinBorrar() {
        assertEquals("Cambio de aceite", CatalogoServicios.normalizar(" Cambio de aceite "));
    }

    @Test
    public void vacioYNullNoInventanValor() {
        assertNull(CatalogoServicios.normalizar(null));
        assertEquals("", CatalogoServicios.normalizar("   "));
    }
}
