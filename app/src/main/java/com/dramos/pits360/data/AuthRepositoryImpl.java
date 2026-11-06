package com.dramos.pits360.data;

import android.content.Context;

import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.ForgotPasswordRequestDto;
import com.dramos.pits360.data.api.dto.ForgotPasswordResponseDto;
import com.dramos.pits360.data.api.dto.LoginRequest;
import com.dramos.pits360.data.api.dto.LoginResponse;
import com.dramos.pits360.data.api.dto.RegisterRequest;
import com.dramos.pits360.model.User;
import com.google.gson.Gson;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Response;

public class AuthRepositoryImpl implements AuthRepository {

    private final RetrofitClient retrofitClient;
    private final TokenStore tokenStore;
    private final Context app;

    public AuthRepositoryImpl(Context context) {
        this.retrofitClient = RetrofitClient.getInstance(context);
        this.tokenStore = retrofitClient.getTokenStore();
        this.app = context.getApplicationContext();
    }

    @Override
    public void login(String email, String password, Callback<User> callback) {
        retrofitClient.getApi().login(new LoginRequest(email, password))
                .enqueue(new retrofit2.Callback<ApiResponse<LoginResponse>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<LoginResponse>> call, Response<ApiResponse<LoginResponse>> response) {
                        ApiResponse<LoginResponse> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            LoginResponse body = envelope.data;
                            if (body.token == null || body.token.isEmpty()) {
                                callback.onError("No se recibió token del servidor");
                                return;
                            }
                            tokenStore.saveToken(body.token);
                            tokenStore.saveProfile(body.id, body.nombre, body.email, body.rol,
                                    body.fotoUrl, body.telefono, body.ciudad, body.tallerId);
                            // Sesion nueva: las citas cacheadas pueden ser de otro taller (403 al aprobar).
                            new CitaRepositoryImpl(app).limpiarCache();
                            callback.onSuccess(new User(body.id, body.nombre, body.email, body.rol));
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else if (envelope != null) {
                            callback.onError("Respuesta vacía del servidor");
                        } else {
                            callback.onError(parseErrorBody(response, "Error de autenticacion: " + response.code()));
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<LoginResponse>> call, Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    @Override
    public void register(String nombre, String email, String password, String telefono, Callback<User> callback) {
        RegisterRequest request = new RegisterRequest();
        request.nombre = nombre;
        request.email = email;
        request.password = password;
        request.telefono = telefono;
        retrofitClient.getApi().register(request)
                .enqueue(new retrofit2.Callback<ApiResponse<LoginResponse>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<LoginResponse>> call, Response<ApiResponse<LoginResponse>> response) {
                        ApiResponse<LoginResponse> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            LoginResponse body = envelope.data;
                            if (body.token == null || body.token.isEmpty()) {
                                callback.onError("No se recibió token del servidor");
                                return;
                            }
                            tokenStore.saveToken(body.token);
                            tokenStore.saveProfile(body.id, body.nombre, body.email, body.rol,
                                    body.fotoUrl, body.telefono, body.ciudad, body.tallerId);
                            callback.onSuccess(new User(body.id, body.nombre, body.email, body.rol));
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else if (envelope != null) {
                            callback.onError("Respuesta vacía del servidor");
                        } else {
                            callback.onError(parseErrorBody(response, "Error de registro: " + response.code()));
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<LoginResponse>> call, Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    @Override
    public void getMe(Callback<User> callback) {
        retrofitClient.getApi().getMe()
                .enqueue(new retrofit2.Callback<ApiResponse<LoginResponse>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<LoginResponse>> call,
                                          Response<ApiResponse<LoginResponse>> response) {
                        ApiResponse<LoginResponse> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            LoginResponse body = envelope.data;
                            tokenStore.saveProfile(body.id, body.nombre, body.email, body.rol,
                                    body.fotoUrl, body.telefono, body.ciudad, body.tallerId);
                            callback.onSuccess(new User(body.id, body.nombre, body.email, body.rol));
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else {
                            callback.onError(parseErrorBody(response, "Error obteniendo perfil: " + response.code()));
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<LoginResponse>> call, Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    @Override
    public void recuperarPassword(String email, Callback<String> callback) {
        retrofitClient.getApi().forgotPassword(new ForgotPasswordRequestDto(email))
                .enqueue(new retrofit2.Callback<ApiResponse<ForgotPasswordResponseDto>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<ForgotPasswordResponseDto>> call,
                                           Response<ApiResponse<ForgotPasswordResponseDto>> response) {
                        ApiResponse<ForgotPasswordResponseDto> envelope = response.body();
                        if (response.isSuccessful() && envelope != null) {
                            // La API ya no devuelve la clave: el message generico es la respuesta.
                            callback.onSuccess(envelope.message != null ? envelope.message
                                    : "Si el correo existe, recibirás instrucciones para restablecer tu contraseña");
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else {
                            callback.onError(parseErrorBody(response, "Error del servidor: " + response.code()));
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<ForgotPasswordResponseDto>> call, Throwable t) {
                        callback.onError("Sin conexión. Revisa tu red e intenta de nuevo.");
                    }
                });
    }

    private String parseErrorBody(Response<?> response, String fallback) {
        try {
            ResponseBody errorBody = response.errorBody();
            if (errorBody != null) {
                String raw = errorBody.string();
                if (raw != null && !raw.trim().isEmpty()) {
                    ApiResponse<?> envelope = new Gson().fromJson(raw, ApiResponse.class);
                    if (envelope != null && envelope.message != null && !envelope.message.trim().isEmpty()) {
                        return envelope.message;
                    }
                }
            }
        } catch (IOException ignored) {
            // ignore: fallback below
        }
        return fallback;
    }
}
