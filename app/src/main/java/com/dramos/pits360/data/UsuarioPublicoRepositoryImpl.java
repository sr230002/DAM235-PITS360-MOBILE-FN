package com.dramos.pits360.data;

import android.content.Context;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.UsuarioPublicoDto;
import com.dramos.pits360.model.User;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Cache en memoria del perfil publico. El endpoint no exige rol admin, asi que
 * cliente y tecnico pueden resolver nombres de su contraparte.
 */
public class UsuarioPublicoRepositoryImpl implements UsuarioPublicoRepository {

    private static volatile UsuarioPublicoRepositoryImpl instance;

    private final Pits360Api api;
    private final Map<String, User> cache = new HashMap<>();

    private UsuarioPublicoRepositoryImpl(Context context) {
        this.api = RetrofitClient.getInstance(context.getApplicationContext()).getApi();
    }

    public static UsuarioPublicoRepositoryImpl getInstance(Context context) {
        if (instance == null) {
            synchronized (UsuarioPublicoRepositoryImpl.class) {
                if (instance == null) {
                    instance = new UsuarioPublicoRepositoryImpl(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void getUsuario(String id, Callback<User> callback) {
        if (id == null || id.isEmpty()) {
            callback.onError("Sin usuario");
            return;
        }
        User cacheado = cache.get(id);
        if (cacheado != null) {
            callback.onSuccess(cacheado);
            return;
        }
        api.getUsuarioPublico(id).enqueue(new retrofit2.Callback<ApiResponse<UsuarioPublicoDto>>() {
            @Override
            public void onResponse(Call<ApiResponse<UsuarioPublicoDto>> call,
                                   Response<ApiResponse<UsuarioPublicoDto>> response) {
                ApiResponse<UsuarioPublicoDto> envelope = response.body();
                if (!response.isSuccessful() || envelope == null || envelope.data == null) {
                    callback.onError(mensaje(envelope, response.code()));
                    return;
                }
                User usuario = map(envelope.data);
                cache.put(id, usuario);
                callback.onSuccess(usuario);
            }

            @Override
            public void onFailure(Call<ApiResponse<UsuarioPublicoDto>> call, Throwable t) {
                callback.onError("Error de red: " + t.getMessage());
            }
        });
    }

    private static User map(UsuarioPublicoDto dto) {
        User usuario = new User(dto.id, dto.nombre, null, dto.rol);
        usuario.telefono = dto.telefono;
        usuario.fotoUrl = dto.fotoUrl;
        usuario.tallerId = dto.tallerId;
        return usuario;
    }

    private static String mensaje(ApiResponse<?> envelope, int code) {
        if (envelope != null && envelope.message != null && !envelope.message.isEmpty()) {
            return envelope.message;
        }
        return "Error del servidor: " + code;
    }
}
