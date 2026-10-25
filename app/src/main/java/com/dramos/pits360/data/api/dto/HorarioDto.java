package com.dramos.pits360.data.api.dto;

/**
 * Horario de taller tal como lo devuelve la API.
 * En el PUT solo viajan diaSemana/horaInicio/horaFin/activo: el repositorio
 * manda una copia sin id ni tallerId (Gson omite los null).
 */
public class HorarioDto {
    public String id;
    public String tallerId;
    public int diaSemana;
    public String horaInicio;
    public String horaFin;
    public boolean activo;
}
