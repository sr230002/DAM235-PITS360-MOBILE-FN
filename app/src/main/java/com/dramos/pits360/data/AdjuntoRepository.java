package com.dramos.pits360.data;

import android.net.Uri;

import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.OrdenAdjuntoDto;

import java.util.List;

public interface AdjuntoRepository {
    /**
     * Subida multipart contra la API. `categoria` en MAYÚSCULAS del enum del
     * backend (CLIENTE_VEHICULO, ORDEN_EVIDENCIA, ...). vehiculoId obligatorio
     * si categoria = CLIENTE_VEHICULO; ordenId si ORDEN_*; descripcion y el
     * resto opcionales (null = no se envían). usuarioId nunca se manda: el
     * servidor lo deduce del JWT.
     */
    void subirAdjunto(Uri uri, String categoria, String vehiculoId, String ordenId,
                      String descripcion, Callback<AdjuntoDto> callback);

    void getAdjuntosVehiculo(String vehiculoId, Callback<List<AdjuntoDto>> callback);

    /** Evidencias de una orden: pivote orden-adjunto con el adjunto anidado. */
    void getAdjuntosOrden(String ordenId, Callback<List<OrdenAdjuntoDto>> callback);

    /** data.eliminado == true → onSuccess(true). */
    void eliminarAdjunto(String adjuntoId, Callback<Boolean> callback);
}
