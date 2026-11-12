package com.dramos.pits360.ui.common;

import android.content.Context;

import com.dramos.pits360.R;
import com.dramos.pits360.model.Cita;

/**
 * Etiquetas de estado de una cita. Cuando la cita ya tiene orden, el estado que
 * ve el usuario es el de la orden (TERMINADA, PAGADA...), no "Convertida".
 */
public final class EstadosCita {

    private EstadosCita() {
    }

    public static String etiqueta(Context c, Cita cita) {
        if (cita == null) return "\u2014";
        String orden = cita.estadoOrden;
        if ("CONVERTIDA".equals(cita.estado) && orden != null && !orden.trim().isEmpty()) {
            return etiquetaOrden(c, orden);
        }
        return etiquetaEstado(c, cita.estado);
    }

    public static String etiquetaEstado(Context c, String estado) {
        if (estado == null) return "\u2014";
        switch (estado) {
            case "PROGRAMADA":
                return c.getString(R.string.home_cita_estado_programada);
            case "CONFIRMADA":
                return c.getString(R.string.home_cita_estado_confirmada);
            case "CONVERTIDA":
                return c.getString(R.string.citas_estado_convertida);
            case "CANCELADA":
                return c.getString(R.string.citas_estado_cancelada);
            case "RECHAZADA":
                return c.getString(R.string.citas_estado_rechazada);
            default:
                return estado.isEmpty() ? "\u2014" : estado;
        }
    }

    public static String etiquetaOrden(Context c, String estadoOrden) {
        if (estadoOrden == null) return "\u2014";
        switch (estadoOrden) {
            case "TERMINADA":
                return c.getString(R.string.cita_estado_terminada);
            case "PAGADA":
                return c.getString(R.string.cita_estado_pagada);
            case "FINALIZADA":
                return c.getString(R.string.cita_estado_finalizada);
            case "ASIGNADA":
                return c.getString(R.string.cita_estado_asignada);
            case "EN_PROCESO":
                return c.getString(R.string.cita_estado_en_proceso);
            case "RECIBIDA":
                return c.getString(R.string.cita_estado_recibida);
            default:
                return estadoOrden.replace('_', ' ');
        }
    }
}
