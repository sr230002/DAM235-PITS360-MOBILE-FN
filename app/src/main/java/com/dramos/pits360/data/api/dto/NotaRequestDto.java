package com.dramos.pits360.data.api.dto;

/** Body de `POST /ordenes/{id}/nota`. El autor lo pone el servidor desde el JWT. */
public class NotaRequestDto {
    public String texto;

    public NotaRequestDto(String texto) {
        this.texto = texto;
    }
}
