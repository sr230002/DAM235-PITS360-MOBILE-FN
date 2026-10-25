package com.dramos.pits360.data.api.dto;

/** Body de POST /ordenes/{id}/cancelar. */
public class CancelarRequestDto {
    public String nota;

    public CancelarRequestDto(String nota) {
        this.nota = nota;
    }
}
