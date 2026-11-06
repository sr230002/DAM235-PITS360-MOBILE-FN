package com.dramos.pits360.ui.admin;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.dramos.pits360.R;

/**
 * Estado activo/inactivo de las pastillas de filtro del admin (D3 y D6).
 *
 * <p>La pastilla activa es relleno {@code action/primary} con la etiqueta en
 * {@code text/on-action}; la inactiva es {@code bg/app} con borde {@code border/default} y
 * etiqueta {@code text/secondary}. Se resuelve en codigo (y no con un selector de estado)
 * porque la etiqueta puede ser la propia pastilla (D3) o una hija dentro de ella (D6).
 */
public final class AdminFiltros {

    private AdminFiltros() {
    }

    /** Deja activa solo la pastilla indicada y repinta el resto como inactivas. */
    public static void seleccionar(Context ctx, View[] chips, View activa) {
        for (View chip : chips) {
            boolean on = chip == activa;
            chip.setBackgroundResource(on ? R.drawable.bg_filtro_chip_on : R.drawable.bg_filtro);
            pintarTexto(ctx, chip, on);
        }
    }

    private static void pintarTexto(Context ctx, View chip, boolean activa) {
        int color = ContextCompat.getColor(ctx,
                activa ? R.color.text_on_action : R.color.text_secondary);
        if (chip instanceof TextView) {
            ((TextView) chip).setTextColor(color);
            return;
        }
        if (chip instanceof ViewGroup) {
            ViewGroup grupo = (ViewGroup) chip;
            for (int i = 0; i < grupo.getChildCount(); i++) {
                View hijo = grupo.getChildAt(i);
                if (hijo instanceof TextView) ((TextView) hijo).setTextColor(color);
            }
        }
    }
}