package com.dramos.pits360.data.api.dto;

/**
 * Envelope estándar del backend: toda respuesta wrapped como {"data": T|null, "message": "...", "method": "..."}.
 */
public class ApiResponse<T> {
    public T data;
    public String message;
    public String method;
}
