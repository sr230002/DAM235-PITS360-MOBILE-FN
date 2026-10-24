package com.dramos.pits360.data.api.dto;

/**
 * Respuesta de PUT /api/perfil.
 * El token va en la RAIZ del envelope (no dentro de data): el backend lo reenvia
 * cuando el correo cambia, porque el JWT queda emitido con el correo nuevo.
 */
public class PerfilResponse extends ApiResponse<PerfilResponse.Datos> {

    public String token;

    /** data del perfil: id, nombre, email, rol, telefono, ciudad y fotoUrl. */
    public static class Datos {
        public String id;
        public String nombre;
        public String email;
        public String rol;
        public String telefono;
        public String ciudad;
        public String fotoUrl;
    }
}
