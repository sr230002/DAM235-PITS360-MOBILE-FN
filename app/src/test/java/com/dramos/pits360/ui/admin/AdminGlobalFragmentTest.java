package com.dramos.pits360.ui.admin;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.dramos.pits360.model.User;

import org.junit.Test;

/** Filtro por rol de la lista de staff; los indices son los de AdminGlobalFragment. */
public class AdminGlobalFragmentTest {

    private static User usuario(String rol) {
        return new User("id-" + rol, "Nombre", "correo@ues.edu.sv", rol);
    }

    @Test
    public void todosMuestraAdminsYTecnicos() {
        assertTrue(AdminGlobalFragment.pasaFiltroRol(usuario("admin"), 0));
        assertTrue(AdminGlobalFragment.pasaFiltroRol(usuario("tecnico"), 0));
    }

    @Test
    public void adminsExcluyeTecnicos() {
        assertTrue(AdminGlobalFragment.pasaFiltroRol(usuario("admin"), 1));
        assertFalse(AdminGlobalFragment.pasaFiltroRol(usuario("tecnico"), 1));
    }

    @Test
    public void tecnicosExcluyeAdmins() {
        assertTrue(AdminGlobalFragment.pasaFiltroRol(usuario("tecnico"), 2));
        assertFalse(AdminGlobalFragment.pasaFiltroRol(usuario("admin"), 2));
    }

    @Test
    public void rolDesconocidoCuentaComoTecnico() {
        assertFalse(AdminGlobalFragment.pasaFiltroRol(usuario("super_admin"), 1));
        assertTrue(AdminGlobalFragment.pasaFiltroRol(usuario(null), 2));
    }
}
