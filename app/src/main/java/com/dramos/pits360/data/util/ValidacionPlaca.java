package com.dramos.pits360.data.util;

import android.content.Context;

import com.dramos.pits360.R;

/**
 * Formato de placa SV (VMT/SERTRACEN): PREFIJO + IDENTIFICADOR + "-2011".
 * Compartido por el alta y la edicion inline del detalle.
 */
public final class ValidacionPlaca {

    /** Prefijos largos primero. Identificador: 1-6 digitos, o 4 caracteres (digito + 3 hex). */
    public static final String PLACA_REGEX =
            "^(AB|MB|RE|CD|CC|MI|CR|PR|P|M|C|A|N|O|D|V|R)([0-9]{1,6}|[0-9][0-9A-F]{3})-2011$";

    public static final int PLACA_MAX = 13;

    private ValidacionPlaca() {}

    public static boolean esValida(String placa) {
        return placa != null && placa.trim().matches(PLACA_REGEX);
    }

    public static String mensajeError(Context ctx) {
        return ctx.getString(R.string.anadir_err_placa_formato);
    }
}
