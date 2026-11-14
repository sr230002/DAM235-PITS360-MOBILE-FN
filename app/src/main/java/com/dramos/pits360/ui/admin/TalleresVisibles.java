package com.dramos.pits360.ui.admin;

import android.content.Context;

import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.model.Taller;

import java.util.ArrayList;
import java.util.List;

/**
 * Selectores de taller del admin: un admin scoped (con taller asignado) solo ve su
 * taller. El resto de roles y el admin global ven la lista completa que devuelve la API.
 */
final class TalleresVisibles {

    private TalleresVisibles() {
    }

    static List<Taller> de(Context context, List<Taller> talleres) {
        String propio = propio(context);
        if (propio == null) return talleres;
        List<Taller> visibles = new ArrayList<>();
        for (Taller taller : talleres) {
            if (propio.equals(taller.id)) visibles.add(taller);
        }
        return visibles;
    }

    /** tallerId del admin scoped; null para admin global, super_admin y demas roles. */
    static String propio(Context context) {
        TokenStore store = new TokenStore(context);
        // super_admin gestiona todas las sucursales aunque el token traiga tallerId.
        if ("super_admin".equalsIgnoreCase(store.getUserRol())) return null;
        return store.isAdmin() ? store.getTallerId() : null;
    }

    /** Solo el admin con taller asignado queda limitado a su sucursal. */
    static boolean scoped(Context context) {
        return propio(context) != null;
    }
}
