package com.dramos.pits360.ui.admin;

import static org.junit.Assert.assertEquals;

import com.dramos.pits360.model.Orden;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class OrdenesAdminFragmentTest {

    private static Orden orden(String numero, String fecha) {
        return new Orden("id-" + numero, numero, "RECIBIDA", null, null, fecha, 0);
    }

    @Test
    public void ordenaPorFechaDescYNumeroDesc() {
        List<Orden> ordenes = new ArrayList<>(Arrays.asList(
                orden("OT-2", "2026-11-02T10:30:00"),
                orden("OT-3", "2026-11-03T08:00:00"),
                orden("OT-1", "2026-11-02T10:30:00")));

        Collections.sort(ordenes, OrdenesAdminFragment.ORDEN_RECIENTE);

        assertEquals("OT-3", ordenes.get(0).numero);
        assertEquals("OT-2", ordenes.get(1).numero);
        assertEquals("OT-1", ordenes.get(2).numero);
    }

    @Test
    public void fechaNulaNoRompeElOrden() {
        List<Orden> ordenes = new ArrayList<>(Arrays.asList(
                orden("OT-1", null), orden("OT-2", "2026-11-02")));

        Collections.sort(ordenes, OrdenesAdminFragment.ORDEN_RECIENTE);

        assertEquals("OT-2", ordenes.get(0).numero);
        assertEquals("OT-1", ordenes.get(1).numero);
    }
}
