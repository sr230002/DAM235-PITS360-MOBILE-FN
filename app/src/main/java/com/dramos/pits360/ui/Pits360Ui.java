package com.dramos.pits360.ui;

import android.content.Context;
import android.view.View;

import androidx.appcompat.widget.Toolbar;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;

import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.google.android.material.snackbar.Snackbar;

/**
 * Azucar syntactico para el icono `notifications_unread` del trail del TopAppBar.
 * El menu ya se inflona desde el XML (`app:menu="@menu/pits360_menu_bell"`); aqui solo
 * se engancha el snackbar, porque en esta fase el tap no navega.
 */
public final class Pits360Ui {

    private Pits360Ui() {}

    /** Muestra "Sin notificaciones" al tocar la campana del toolbar. */
    public static void onBellClicked(Toolbar toolbar, View snackbarAnchor) {
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notificaciones) {
                Snackbar.make(snackbarAnchor, R.string.sin_notificaciones,
                        Snackbar.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });
    }

    /**
     * Barra superior de una pantalla: hamburguesa en los destinos principales
     * (abren el drawer) y flecha atras en el resto (regresa en la pila).
     */
    public static void setupTopBar(Toolbar toolbar, View root) {
        NavController navController = Navigation.findNavController(root);
        NavDestination destination = navController.getCurrentDestination();
        int destinationId = destination != null ? destination.getId() : 0;
        final boolean principal = esPrincipal(destinationId);

        toolbar.setNavigationIcon(principal ? R.drawable.ic_dehaze : R.drawable.ic_arrow_back);
        toolbar.setNavigationOnClickListener(v -> {
            if (principal) {
                Context context = root.getContext();
                if (context instanceof MainActivity) {
                    ((MainActivity) context).openDrawer();
                }
            } else {
                navController.popBackStack();
            }
        });
    }

    /** Destinos raiz de cada rol: el menu lateral aplica en ellos. */
    private static boolean esPrincipal(int destinationId) {
        return destinationId == R.id.homeFragment
                || destinationId == R.id.misCitasFragment
                || destinationId == R.id.directorioFragment
                || destinationId == R.id.perfilClienteFragment
                || destinationId == R.id.tecnicoOrdenesFragment
                || destinationId == R.id.tecnicoPerfilFragment
                || destinationId == R.id.dashboardAdminFragment
                || destinationId == R.id.solicitudesFragment
                || destinationId == R.id.ordenesAdminFragment
                || destinationId == R.id.catalogoFragment
                || destinationId == R.id.configuracionFragment
                || destinationId == R.id.perfilAdminFragment
                || destinationId == R.id.tecnicosAdminFragment
                || destinationId == R.id.adminGlobalFragment
                || destinationId == R.id.mapFragment;
    }
}
