package com.dramos.pits360.data.api.dto;

/** Body de POST /ordenes/{id}/asignar-tecnico y POST /citas/{id}/convertir. */
public class AsignarTecnicoRequestDto {
    public String tecnicoId;

    public AsignarTecnicoRequestDto(String tecnicoId) {
        this.tecnicoId = tecnicoId;
    }
}
