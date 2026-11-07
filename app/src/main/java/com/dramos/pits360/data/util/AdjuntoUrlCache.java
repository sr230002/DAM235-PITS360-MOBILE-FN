package com.dramos.pits360.data.util;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Cache de la url de la foto de cada vehiculo. Un id ausente se recuerda como
 * "sin adjunto": un mismo vehicleId cuesta como maximo un GET por proceso.
 * Sin dependencias de Android para poder probarlo en JVM.
 */
final class AdjuntoUrlCache {

    private final Map<String, String> urls = new HashMap<>();
    private final Set<String> sinFoto = new HashSet<>();
    private final Set<String> enCurso = new HashSet<>();

    /** Url conocida o null si aun no se sabe. */
    synchronized String url(String vehiculoId) {
        return urls.get(vehiculoId);
    }

    /** true cuando el API ya respondio que el vehiculo no tiene adjunto. */
    synchronized boolean sinFoto(String vehiculoId) {
        return sinFoto.contains(vehiculoId);
    }

    /** false si otro bind ya esta pidiendo este id. */
    synchronized boolean empezar(String vehiculoId) {
        return enCurso.add(vehiculoId);
    }

    /**
     * Guarda el resultado y libera el id en vuelo.
     * url null = no se sabe (fallo de red): no se cachea.
     * url vacia = el API confirmo que no hay foto.
     */
    synchronized void recordar(String vehiculoId, String url) {
        enCurso.remove(vehiculoId);
        if (url == null) {
            return;
        }
        if (url.isEmpty()) {
            sinFoto.add(vehiculoId);
            return;
        }
        sinFoto.remove(vehiculoId);
        urls.put(vehiculoId, url);
    }

    /** La foto cambio: la proxima lectura vuelve a pedir el adjunto. */
    synchronized void invalidar(String vehiculoId) {
        enCurso.remove(vehiculoId);
        sinFoto.remove(vehiculoId);
        urls.remove(vehiculoId);
    }
}
