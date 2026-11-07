package com.dramos.pits360.data.util;

import java.util.Locale;

/** Valores de combustible tal como viajan a la API, con etiqueta legible para la UI. */
public final class Combustible {

    public static final String GASOLINA = "GASOLINA";
    public static final String DIESEL = "DIESEL";
    public static final String ELECTRICO = "ELECTRICO";
    public static final String HIBRIDO = "HIBRIDO";

    private Combustible() {}

    /** null si no hay dato; nunca un chip vacio. */
    public static String etiqueta(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        String v = valor.trim().toUpperCase(Locale.ROOT);
        switch (v) {
            case GASOLINA: return "Gasolina";
            case DIESEL: return "Diésel";
            case ELECTRICO: return "Eléctrico";
            case HIBRIDO: return "Híbrido";
            default: return v;
        }
    }
}
