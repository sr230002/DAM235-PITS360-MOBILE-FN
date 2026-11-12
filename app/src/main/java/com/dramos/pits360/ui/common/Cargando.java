package com.dramos.pits360.ui.common;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.dramos.pits360.R;

/**
 * Estados de carga con skeletons. Solo se llama cuando la pantalla no tiene datos
 * previos: con cache se pinta la cache y el pulso nunca aparece.
 */
public final class Cargando {

    private Cargando() {}

    /** Lista: tres filas skeleton con pulso. */
    public static void lista(ViewGroup box) {
        mostrar(box, R.layout.view_skeleton_row, 3);
    }

    /** Detalle: una tarjeta skeleton 16:9. */
    public static void tarjeta(ViewGroup box) {
        mostrar(box, R.layout.view_skeleton_card, 1);
    }

    /** Oculta el skeleton y detiene el pulso. */
    public static void listo(ViewGroup box) {
        if (box == null) return;
        Object tag = box.getTag();
        if (tag instanceof Animator) {
            ((Animator) tag).cancel();
            box.setTag(null);
        }
        box.setAlpha(1f);
        box.setVisibility(View.GONE);
    }

    private static void mostrar(ViewGroup box, int layout, int veces) {
        if (box == null) return;
        if (box.getChildCount() == 0) {
            LayoutInflater inflater = LayoutInflater.from(box.getContext());
            for (int i = 0; i < veces; i++) {
                inflater.inflate(layout, box, true);
            }
        }
        box.setVisibility(View.VISIBLE);
        if (box.getTag() instanceof Animator) return;
        // Respeta "quitar animaciones" del sistema (accesibilidad / ahorro de bateria).
        float escala = Settings.Global.getFloat(box.getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        if (escala == 0f) return;
        Animator animator = AnimatorInflater.loadAnimator(box.getContext(), R.animator.pulse_alpha);
        animator.setTarget(box);
        animator.start();
        box.setTag(animator);
    }
}
