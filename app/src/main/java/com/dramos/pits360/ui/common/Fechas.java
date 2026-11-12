package com.dramos.pits360.ui.common;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatos de fecha y hora de la UI. Sin java.time: minSdk 24. */
public final class Fechas {

    private Fechas() {}

    /**
     * "08:00:00" o "17:00" -> "8:00 AM" / "5:00 PM".
     * Si no parsea, devuelve el texto original en vez de inventar una hora.
     */
    public static String formatearHora(String hora) {
        if (hora == null) return "";
        String[] partes = hora.trim().split(":");
        if (partes.length < 2) return hora;
        try {
            int h = Integer.parseInt(partes[0]);
            int m = Integer.parseInt(partes[1]);
            if (h < 0 || h > 23 || m < 0 || m > 59) return hora;
            int h12 = h % 12;
            return String.format(Locale.US, "%d:%02d %s",
                    h12 == 0 ? 12 : h12, m, h < 12 ? "AM" : "PM");
        } catch (NumberFormatException e) {
            return hora;
        }
    }

    /** "2026-11-24" -> "24 nov"; invalido devuelve el original. */
    public static String formatearFecha(String fecha) {
        if (fecha == null) return "";
        try {
            Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha);
            if (parsed == null) return fecha;
            return new SimpleDateFormat("dd MMM", new Locale("es", "ES")).format(parsed);
        } catch (Exception e) {
            return fecha;
        }
    }

    private static final String[] ENTRADAS_FECHA_HORA = {
            "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm"
    };

    /** "2026-11-23 19:46" o "2026-11-23T19:46:00" -> "23/11/2026 · 19:46". */
    public static String formatearFechaHora(String fecha) {
        if (fecha == null) return "";
        String texto = fecha.trim();
        for (String patron : ENTRADAS_FECHA_HORA) {
            try {
                SimpleDateFormat entrada = new SimpleDateFormat(patron, Locale.US);
                entrada.setLenient(false);
                Date parsed = entrada.parse(texto);
                if (parsed == null) continue;
                return new SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US).format(parsed);
            } catch (Exception ignorado) {
                // Prueba el siguiente patron.
            }
        }
        return fecha;
    }
}
