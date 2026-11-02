package com.dramos.pits360.data;

import android.content.Context;

import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.data.api.dto.PerfilResponse;
import com.dramos.pits360.model.User;

import retrofit2.Response;

public class UsuarioRepositoryImpl implements UsuarioRepository {

    private final RetrofitClient retrofitClient;
    private final TokenStore tokenStore;
    private final UsuarioLocalRepository usuarioLocal;

    public UsuarioRepositoryImpl(Context context) {
        this.retrofitClient = RetrofitClient.getInstance(context);
        this.tokenStore = retrofitClient.getTokenStore();
        this.usuarioLocal = new UsuarioLocalRepository(context);
    }

    @Override
    public void actualizarPerfil(PerfilRequest request, Callback<User> callback) {
        retrofitClient.getApi().actualizarPerfil(request)
                .enqueue(new retrofit2.Callback<PerfilResponse>() {
                    @Override
                    public void onResponse(retrofit2.Call<PerfilResponse> call,
                                          Response<PerfilResponse> response) {
                        PerfilResponse envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            PerfilResponse.Datos data = envelope.data;
                            // Token nuevo: el backend lo reenvia en la raiz cuando cambia el correo.
                            if (envelope.token != null && !envelope.token.isEmpty()) {
                                tokenStore.saveToken(envelope.token);
                            }
                            // El servidor puede omitir campos: conservar los ya guardados.
                            String email = data.email != null ? data.email : tokenStore.getUserEmail();
                            String rol = data.rol != null ? data.rol : tokenStore.getUserRol();
                            String telefono = data.telefono != null ? data.telefono : request.telefono;
                            String ciudad = data.ciudad != null ? data.ciudad : request.ciudad;
                            String fotoUrl = data.fotoUrl != null ? data.fotoUrl
                                    : (request.fotoUrl != null ? request.fotoUrl : tokenStore.getUserFotoUrl());
                            tokenStore.saveProfile(
                                    data.id != null ? data.id : tokenStore.getUserId(),
                                    data.nombre != null ? data.nombre : tokenStore.getUserNombre(),
                                    email,
                                    rol,
                                    fotoUrl, telefono, ciudad, null);
                            usuarioLocal.actualizarPerfil(
                                    email,
                                    data.nombre,
                                    telefono,
                                    ciudad,
                                    fotoUrl,
                                    request.passwordNueva,
                                    rol);
                            callback.onSuccess(new User(data.id, data.nombre, email, rol));
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else {
                            callback.onError("Error actualizando perfil: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<PerfilResponse> call, Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }
}
