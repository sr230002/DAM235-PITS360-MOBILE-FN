package com.dramos.pits360.data.util;

import android.content.Context;

import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.api.dto.AdjuntoDto;

import java.util.List;

/**
 * URL canonica de la foto de cada vehiculo. Lista y detalle piden la MISMA url
 * (asi Coil reusa memoria y disco) y el JSON de adjuntos se pide una sola vez.
 */
public final class AdjuntoUrlRepo {

    private static final AdjuntoUrlCache cache = new AdjuntoUrlCache();

    private AdjuntoUrlRepo() {}

    /** null cuando el vehiculo no tiene adjunto (o la API fallo). */
    public static void urlDeVehiculo(Context ctx, String vehiculoId, Callback<String> callback) {
        if (vehiculoId == null) {
            callback.onSuccess(null);
            return;
        }
        String enMemoria = cache.url(vehiculoId);
        if (enMemoria != null) {
            callback.onSuccess(enMemoria);
            return;
        }
        if (cache.sinFoto(vehiculoId)) {
            // El API ya dijo que no hay adjunto: no se vuelve a preguntar.
            callback.onSuccess(null);
            return;
        }
        if (!cache.empezar(vehiculoId)) {
            // Otro bind ya la esta pidiendo: este pinta el fallback y el proximo acierta.
            callback.onSuccess(null);
            return;
        }
        new AdjuntoRepositoryImpl(ctx).getAdjuntosVehiculo(vehiculoId,
                new Callback<List<AdjuntoDto>>() {
                    @Override
                    public void onSuccess(List<AdjuntoDto> result) {
                        String url = primeraUrl(result);
                        // Lista vacia = sin adjunto confirmado: se recuerda para no repetir el GET.
                        cache.recordar(vehiculoId, url != null ? url : "");
                        callback.onSuccess(url);
                    }

                    @Override
                    public void onError(String message) {
                        // 404 = no hay adjunto. Otro fallo no se cachea: la foto apareceria nunca.
                        cache.recordar(vehiculoId,
                                message != null && message.contains("404") ? "" : null);
                        callback.onSuccess(null);
                    }
                });
    }

    /** La foto cambio: la proxima lectura vuelve a pedir el adjunto. */
    public static void invalidar(String vehiculoId) {
        cache.invalidar(vehiculoId);
    }

    private static String primeraUrl(List<AdjuntoDto> adjuntos) {
        if (adjuntos == null) return null;
        for (AdjuntoDto a : adjuntos) {
            if (a.url != null && !a.url.isEmpty()) return a.url;
        }
        return null;
    }
}
