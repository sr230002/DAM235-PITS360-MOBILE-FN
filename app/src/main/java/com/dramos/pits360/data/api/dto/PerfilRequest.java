package com.dramos.pits360.data.api.dto;

/**
 * Body de PUT /api/perfil.
 * Gson serializa los campos publicos tal cual: nombre, telefono, ciudad, email,
 * fotoUrl, passwordActual, passwordNueva. Los campos en null NO se envian:
 * el cambio de clave manda solo las contrasenas y el resto queda intacto.
 */
public class PerfilRequest {
    public String nombre;
    public String telefono;
    public String ciudad;
    public String email;
    public String fotoUrl;
    public String passwordActual;
    public String passwordNueva;

    public PerfilRequest() {}

    public PerfilRequest(String nombre, String telefono, String ciudad, String email, String fotoUrl,
                         String passwordActual, String passwordNueva) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.ciudad = ciudad;
        this.email = email;
        this.fotoUrl = fotoUrl;
        this.passwordActual = passwordActual;
        this.passwordNueva = passwordNueva;
    }
}
