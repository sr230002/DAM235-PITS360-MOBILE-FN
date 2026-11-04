package com.dramos.pits360.data;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.EliminadoDto;
import com.dramos.pits360.data.api.dto.OrdenAdjuntoDto;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Response;

/**
 * Adjuntos: multipart contra la API (nunca directo a Cloudinary).
 * Lee el archivo por ContentResolver en un hilo IO y encola con Retrofit
 * (mismo patrón Callback que AuthRepositoryImpl); el token ya lo añade
 * AuthInterceptor. Categorías del backend en MAYÚSCULAS (CLIENTE_VEHICULO...).
 */
public class AdjuntoRepositoryImpl implements AdjuntoRepository {

    private static final long MAX_ADJUNTO_BYTES = 5L * 1024 * 1024; // límite del servidor

    private final Context context;
    private final Pits360Api api;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();

    public AdjuntoRepositoryImpl(Context context) {
        this.context = context.getApplicationContext();
        this.api = RetrofitClient.getInstance(this.context).getApi();
    }

    @Override
    public void subirAdjunto(Uri uri, String categoria, String vehiculoId, String ordenId,
                             String descripcion, Callback<AdjuntoDto> callback) {
        ioExecutor.execute(() -> {
            if (tamanoUri(uri) > MAX_ADJUNTO_BYTES) {
                main(() -> callback.onError("El archivo supera el límite de 5 MB"));
                return;
            }
            MultipartBody.Part file = crearPart(uri);
            if (file == null) {
                main(() -> callback.onError("No se pudo leer el archivo seleccionado"));
                return;
            }
            api.subirAdjunto(file, textoPart(categoria),
                            textoPart(vehiculoId), textoPart(ordenId), textoPart(descripcion))
                    .enqueue(new retrofit2.Callback<ApiResponse<AdjuntoDto>>() {
                        @Override
                        public void onResponse(retrofit2.Call<ApiResponse<AdjuntoDto>> call,
                                               Response<ApiResponse<AdjuntoDto>> response) {
                            ApiResponse<AdjuntoDto> envelope = response.body();
                            if (response.isSuccessful() && envelope != null && envelope.data != null) {
                                callback.onSuccess(envelope.data);
                            } else if (envelope != null && envelope.message != null) {
                                callback.onError(envelope.message);
                            } else {
                                callback.onError("Error de subida: " + response.code());
                            }
                        }

                        @Override
                        public void onFailure(retrofit2.Call<ApiResponse<AdjuntoDto>> call,
                                              Throwable t) {
                            callback.onError("Error de red subiendo adjunto: " + t.getMessage());
                        }
                    });
        });
    }

    @Override
    public void getAdjuntosVehiculo(String vehiculoId, Callback<List<AdjuntoDto>> callback) {
        api.getAdjuntosVehiculo(vehiculoId)
                .enqueue(new retrofit2.Callback<ApiResponse<List<AdjuntoDto>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<AdjuntoDto>>> call,
                                           Response<ApiResponse<List<AdjuntoDto>>> response) {
                        ApiResponse<List<AdjuntoDto>> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            callback.onSuccess(envelope.data);
                        } else {
                            callback.onError("Error listando adjuntos: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<AdjuntoDto>>> call,
                                          Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    @Override
    public void getAdjuntosOrden(String ordenId, Callback<List<OrdenAdjuntoDto>> callback) {
        api.getAdjuntosOrden(ordenId)
                .enqueue(new retrofit2.Callback<ApiResponse<List<OrdenAdjuntoDto>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<OrdenAdjuntoDto>>> call,
                                           Response<ApiResponse<List<OrdenAdjuntoDto>>> response) {
                        ApiResponse<List<OrdenAdjuntoDto>> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            callback.onSuccess(envelope.data);
                        } else {
                            callback.onError("Error listando evidencias: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<OrdenAdjuntoDto>>> call,
                                          Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    @Override
    public void eliminarAdjunto(String adjuntoId, Callback<Boolean> callback) {
        api.eliminarAdjunto(adjuntoId)
                .enqueue(new retrofit2.Callback<ApiResponse<EliminadoDto>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<EliminadoDto>> call,
                                           Response<ApiResponse<EliminadoDto>> response) {
                        ApiResponse<EliminadoDto> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            callback.onSuccess(envelope.data.eliminado);
                        } else {
                            callback.onError("Error eliminando adjunto: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<EliminadoDto>> call,
                                          Throwable t) {
                        callback.onError("Error de red: " + t.getMessage());
                    }
                });
    }

    // Helpers ---------------------------------------------------------------

    private static RequestBody textoPart(String valor) {
        return valor == null ? null
                : RequestBody.create(valor, MediaType.parse("text/plain"));
    }

    private long tamanoUri(Uri uri) {
        try (ParcelFileDescriptor pfd =
                     context.getContentResolver().openFileDescriptor(uri, "r")) {
            return pfd.getStatSize();
        } catch (Exception e) {
            return -1;
        }
    }

    /** Lee bytes del Uri y arma el part `file` con mime y nombre reales. null si falla. */
    private MultipartBody.Part crearPart(Uri uri) {
        try {
            String nombre = nombreArchivo(uri);
            String mime = context.getContentResolver().getType(uri);
            if (mime == null || "application/octet-stream".equals(mime)) {
                // file:// no trae mime: el servidor solo acepta jpeg/png/webp/pdf.
                String n = nombre.toLowerCase(java.util.Locale.ROOT);
                if (n.endsWith(".png")) {
                    mime = "image/png";
                } else if (n.endsWith(".webp")) {
                    mime = "image/webp";
                } else if (n.endsWith(".pdf")) {
                    mime = "application/pdf";
                } else {
                    mime = "image/jpeg";
                }
            }
            byte[] bytes = leerBytes(uri);
            if (bytes == null) return null;
            RequestBody body = RequestBody.create(bytes, MediaType.parse(mime));
            return MultipartBody.Part.createFormData("file", nombre, body);
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] leerBytes(Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, leidos);
            }
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    private String nombreArchivo(Uri uri) {
        try (Cursor c = context.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0 && c.getString(idx) != null) return c.getString(idx);
            }
        } catch (Exception ignored) {
        }
        return "adjunto.jpg";
    }

    /** Callbacks sincronos (fuera de Retrofit) deben tocar UI en el hilo principal. */
    private static void main(Runnable r) {
        new Handler(Looper.getMainLooper()).post(r);
    }
}
