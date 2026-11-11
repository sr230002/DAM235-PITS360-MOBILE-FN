package com.dramos.pits360.data.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Edad de la cache por tipo de dato. Dentro de la vigencia la pantalla pinta
 * Room y no toca la red: navegar entre tabs no repite los GETs.
 */
public final class Timestamps {

    public static final String VEHICULOS = "vehiculos";
    public static final String CITAS = "citas";
    public static final String TALLERES = "talleres";
    public static final String SERVICIOS = "servicios";
    public static final String ORDENES = "ordenes";

    /** 60 s: suficiente para que una vuelta por los 5 tabs cueste 0 requests. */
    static final long VIGENCIA_MS = 60_000L;

    private static final String PREFS_NAME = "pits360_prefs";

    private Timestamps() {}

    /** Marca el tipo como recien traido del servidor. */
    public static void marcar(Context context, String tipo) {
        if (context == null) {
            return;
        }
        prefs(context).edit().putLong(clave(tipo), System.currentTimeMillis()).apply();
    }

    /** Invalida el tipo: la proxima consulta vuelve a pedir al servidor. */
    public static void invalidar(Context context, String tipo) {
        if (context == null) {
            return;
        }
        prefs(context).edit().putLong(clave(tipo), 0L).apply();
    }

    /** false sin contexto (tests inyectados) o si la marca no existe. */
    public static boolean fresco(Context context, String tipo) {
        if (context == null) {
            return false;
        }
        return vigente(prefs(context).getLong(clave(tipo), 0L), System.currentTimeMillis());
    }

    /** true si la marca cae dentro de la vigencia (reloj hacia atras = no vigente). */
    static boolean vigente(long marca, long ahora) {
        if (marca <= 0L) {
            return false;
        }
        long edad = ahora - marca;
        return edad >= 0L && edad < VIGENCIA_MS;
    }

    private static String clave(String tipo) {
        return "ts_" + tipo;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
