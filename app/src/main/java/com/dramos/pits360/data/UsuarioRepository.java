package com.dramos.pits360.data;

import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.model.User;

/**
 * Operaciones del usuario autenticado sobre su propio perfil.
 */
public interface UsuarioRepository {
    /**
     * Actualiza el perfil (PUT /api/perfil). El body trae nombre, telefono, ciudad,
     * email y fotoUrl; las contrasenas solo se mandan si el usuario cambia la clave.
     * Actualiza el TokenStore (incluido el token nuevo si el correo cambio) y Room.
     */
    void actualizarPerfil(PerfilRequest request, Callback<User> callback);
}
