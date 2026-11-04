package com.dramos.pits360.data;

import com.dramos.pits360.model.User;

/** Perfil publico de cualquier usuario, cacheado en memoria por id. */
public interface UsuarioPublicoRepository {
    void getUsuario(String id, Callback<User> callback);
}
