package com.dramos.pits360.data.api.dto;

/**
 * Pivote orden-adjunto del backend. El adjunto real viene anidado en
 * {@link #adjunto}; los demas campos son metadatos del pivote.
 */
public class OrdenAdjuntoDto {
    public String ordenAdjuntoId;
    public String ordenId;
    public String adjuntoId;
    public String descripcion;
    public Boolean visible;
    public Boolean esPrincipal;
    public AdjuntoDto adjunto;
}
