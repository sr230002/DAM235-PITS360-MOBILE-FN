package com.dramos.pits360.data.api.dto;

/** Body de POST /ordenes/{id}/avance. */
public class AvanceRequestDto {
    public String estado;
    public String nota;

    public AvanceRequestDto(String estado, String nota) {
        this.estado = estado;
        this.nota = nota;
    }
}
