package com.dramos.pits360.data.api.dto;

/**
 * Body de POST /usuarios/tecnicos y PUT /usuarios/{id}.
 * Gson omite los campos null: en el update solo viajan los que se rellenan
 * (password es opcional; email no se actualiza).
 */
public class TecnicoRequestDto {
    public String nombre;
    public String email;
    public String password;
    public String telefono;
    public String tallerId;
    /** "admin" o "tecnico"; el backend valida. Ausente = tecnico. */
    public String rol;
}
