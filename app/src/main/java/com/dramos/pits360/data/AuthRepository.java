package com.dramos.pits360.data;

import com.dramos.pits360.model.User;

public interface AuthRepository {
    void login(String email, String password, Callback<User> callback);
    void register(String nombre, String email, String password, String telefono, Callback<User> callback);
    void getMe(Callback<User> callback);

    /** On success entrega el mensaje generico del backend (no hay clave en la respuesta). */
    void recuperarPassword(String email, Callback<String> callback);
}
