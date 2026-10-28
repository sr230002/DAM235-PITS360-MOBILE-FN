package com.dramos.pits360.data.api.dto;

/**
 * Adjunto del backend (Cloudinary). La data de las respuestas de adjuntos.
 * Los campos `descripcion`/`visible`/`esPrincipal` llegan solo en los
 * listados de orden; Gson los deja null en los demás.
 */
public class AdjuntoDto {
    public String adjuntoId;
    public String url;
    public String publicId;
    public String tipoArchivo;
    public String formato;
    public long tamano;
    public String nombreOriginal;
    public String fechaCreacion;
    public String descripcion;
    public Boolean visible;
    public Boolean esPrincipal;
}
