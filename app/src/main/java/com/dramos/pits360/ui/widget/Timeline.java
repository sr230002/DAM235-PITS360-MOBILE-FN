package com.dramos.pits360.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dramos.pits360.R;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.ui.common.EstadosCita;
import com.dramos.pits360.ui.common.Fechas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Timeline vertical de orden_eventos: linea continua a la izquierda, un nodo por evento
 * (relleno = hecho, anillo = actual, gris = pendiente) y el detalle a la derecha.
 * El contenedor hereda fondo y padding: aqui solo se anaden filas.
 */
public final class Timeline {

    /** Flujo de una orden: decide que nodo es futuro respecto al estado actual. */
    private static final String[] FLUJO = {"RECIBIDA", "ASIGNADA", "EN_PROCESO",
            "TERMINADA", "PAGADA", "FINALIZADA"};

    private static final int RAIL_DP = 24;
    private static final int NODO_RADIO_DP = 5;
    private static final int NODO_CENTRO_DP = 9;
    private static final int ESPACIO_DP = 12;

    private Timeline() {}

    public static void render(LinearLayout container, List<OrdenEvento> eventos) {
        render(container, eventos, null);
    }

    /**
     * @param estadoActual estado de la orden; todo evento posterior en {@link #FLUJO}
     *                     se pinta como pendiente. null: el ultimo evento es el actual.
     */
    public static void render(LinearLayout container, List<OrdenEvento> eventos,
                              @Nullable String estadoActual) {
        Context ctx = container.getContext();
        container.removeAllViews();
        if (eventos == null || eventos.isEmpty()) {
            container.addView(mensaje(ctx, R.string.timeline_sin_eventos));
            return;
        }
        // Orden cronologico aunque el servidor cambie el orden de la respuesta.
        List<OrdenEvento> ordenados = new ArrayList<>(eventos);
        Collections.sort(ordenados, (a, b) -> clave(a).compareTo(clave(b)));
        int actual = indice(estadoActual);
        for (int i = 0; i < ordenados.size(); i++) {
            OrdenEvento evento = ordenados.get(i);
            int idx = indice(evento.estado);
            boolean esActual;
            boolean pendiente;
            if (actual >= 0 && idx >= 0) {
                esActual = idx == actual;
                pendiente = idx > actual;
            } else {
                esActual = i == ordenados.size() - 1;
                pendiente = false;
            }
            // "ordenados" va ascendente por fecha: repetido = mismo estado que el anterior.
            boolean repetido = i > 0 && evento.estado != null
                    && evento.estado.equals(ordenados.get(i - 1).estado);
            container.addView(fila(ctx, evento, esActual, pendiente, repetido,
                    i > 0, i < ordenados.size() - 1));
        }
    }

    /** Mensaje unico (error de red, lista vacia) en el mismo contenedor. */
    public static void mensaje(LinearLayout container, int texto) {
        container.removeAllViews();
        container.addView(mensaje(container.getContext(), texto));
    }

    private static int indice(@Nullable String estado) {
        if (estado == null) return -1;
        for (int i = 0; i < FLUJO.length; i++) {
            if (FLUJO[i].equals(estado)) return i;
        }
        return -1;
    }

    private static String clave(OrdenEvento evento) {
        return evento.fecha != null ? evento.fecha : "";
    }

    private static LinearLayout fila(Context ctx, OrdenEvento evento, boolean actual,
                                     boolean pendiente, boolean repetido,
                                     boolean arriba, boolean abajo) {
        LinearLayout fila = new LinearLayout(ctx);
        fila.setOrientation(LinearLayout.HORIZONTAL);

        int colorNodo = ContextCompat.getColor(ctx,
                pendiente ? R.color.border_default
                        : actual ? R.color.action_primary
                                : R.color.status_success);
        fila.addView(new Rail(ctx, ContextCompat.getColor(ctx, R.color.border_default),
                        colorNodo, !actual, arriba, abajo),
                new LinearLayout.LayoutParams(dp(ctx, RAIL_DP),
                        LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout columna = new LinearLayout(ctx);
        columna.setOrientation(LinearLayout.VERTICAL);
        columna.setPadding(dp(ctx, ESPACIO_DP), 0, 0, dp(ctx, ESPACIO_DP));

        String nota = evento.nota != null ? evento.nota.trim() : "";

        TextView titulo = new TextView(ctx);
        // Estado repetido con nota: es una actualizacion, no un estado nuevo.
        titulo.setText(repetido && !nota.isEmpty()
                ? ctx.getString(R.string.timeline_actualizacion)
                : EstadosCita.etiquetaOrden(ctx, evento.estado));
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titulo.setTypeface(Typeface.DEFAULT_BOLD);
        titulo.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        columna.addView(titulo);

        String fecha = Fechas.formatearFechaHora(evento.fecha);
        if (!fecha.isEmpty()) {
            TextView tvFecha = new TextView(ctx);
            tvFecha.setText(fecha);
            tvFecha.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tvFecha.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(ctx, 2);
            columna.addView(tvFecha, lp);
        }

        if (!nota.isEmpty()) {
            TextView tvNota = new TextView(ctx);
            tvNota.setText(nota);
            tvNota.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvNota.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(ctx, 4);
            columna.addView(tvNota, lp);
        }

        fila.addView(columna, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return fila;
    }

    private static TextView mensaje(Context ctx, int texto) {
        TextView tv = new TextView(ctx);
        tv.setText(texto);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
        tv.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));
        return tv;
    }

    private static int dp(Context ctx, int valor) {
        return Math.round(valor * ctx.getResources().getDisplayMetrics().density);
    }

    /** Columna izquierda: linea vertical partida en dos tramos y el nodo encima. */
    private static final class Rail extends View {

        private final Paint linea = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint nodo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radio;
        private final float centroY;
        private final boolean tramoArriba;
        private final boolean tramoAbajo;

        Rail(Context ctx, int colorLinea, int colorNodo, boolean relleno,
             boolean tramoArriba, boolean tramoAbajo) {
            super(ctx);
            float densidad = ctx.getResources().getDisplayMetrics().density;
            radio = NODO_RADIO_DP * densidad;
            centroY = NODO_CENTRO_DP * densidad;
            this.tramoArriba = tramoArriba;
            this.tramoAbajo = tramoAbajo;
            linea.setColor(colorLinea);
            linea.setStrokeWidth(2 * densidad);
            nodo.setColor(colorNodo);
            nodo.setStyle(relleno ? Paint.Style.FILL : Paint.Style.STROKE);
            nodo.setStrokeWidth(2 * densidad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float centroX = getWidth() / 2f;
            // El primer nodo no lleva linea encima ni el ultimo debajo.
            if (tramoArriba) canvas.drawLine(centroX, 0, centroX, centroY, linea);
            if (tramoAbajo) canvas.drawLine(centroX, centroY, centroX, getHeight(), linea);
            canvas.drawCircle(centroX, centroY, radio, nodo);
        }
    }
}
