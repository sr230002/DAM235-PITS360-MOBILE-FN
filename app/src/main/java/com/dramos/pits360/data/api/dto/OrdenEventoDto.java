package com.dramos.pits360.data.api.dto;

/** Evento del timeline de una orden: GET /ordenes/{id}/eventos. */
public class OrdenEventoDto {
    public String id;
    public String ordenId;
    public String estado;
    public String nota;
    public String usuarioId;
    public String fecha;
}
