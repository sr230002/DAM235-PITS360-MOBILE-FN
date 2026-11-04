package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.util.PeticionUnica;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.Servicio;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class ServicioRepositoryImpl implements ServicioRepository {

    private static final String CLAVE = "servicios";

    private final RetrofitClient retrofitClient;
    private final AppDatabase db;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();
    private final Context app;

    public ServicioRepositoryImpl(Context context) {
        Context app = context.getApplicationContext();
        this.app = app;
        this.retrofitClient = RetrofitClient.getInstance(app);
        this.db = AppDatabase.getInstance(app);
    }

    @Override
    public void getServicios(Callback<List<Servicio>> callback) {
        getServiciosDeCache(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> cache) {
                if (!cache.isEmpty() && Timestamps.fresco(app, Timestamps.SERVICIOS)) {
                    callback.onSuccess(cache);
                    return;
                }
                pedirServicios(callback);
            }

            @Override
            public void onError(String message) {
                pedirServicios(callback);
            }
        });
    }

    /** Snapshot de Room sin red: pintado inmediato. Lista vacia = no hay cache. */
    @Override
    public void getServiciosDeCache(Callback<List<Servicio>> callback) {
        ioExecutor.execute(() -> {
            try {
                List<Servicio> mapped = mapAll(db.servicioDao().getAll());
                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(
                        () -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private void pedirServicios(Callback<List<Servicio>> callback) {
        // Marca de intento: un fallo de red tampoco repite el GET en cada visita.
        Timestamps.marcar(app, Timestamps.SERVICIOS);
        PeticionUnica.ejecutar(CLAVE, callback, cb -> retrofitClient.getApi().getServicios()
                .enqueue(new retrofit2.Callback<ApiResponse<List<ServicioEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<ServicioEntity>>> call,
                                           Response<ApiResponse<List<ServicioEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                            List<ServicioEntity> entities = response.body().data;
                            ioExecutor.execute(() -> {
                                try {
                                    // Pull = reemplazo: los servicios borrados en el servidor salen de Room.
                                    db.runInTransaction(() -> {
                                        db.servicioDao().deleteAll();
                                        db.servicioDao().insertAll(entities);
                                    });
                                } catch (Exception e) {
                                    new Handler(Looper.getMainLooper()).post(() -> cb.onError("Error de cache local: " + e.getMessage()));
                                }
                            });
                            cb.onSuccess(mapAll(entities));
                        } else {
                            loadFromCache(cb, null);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<ServicioEntity>>> call, Throwable t) {
                        loadFromCache(cb, t);
                    }
                }));
    }

    @Override
    public void serviciosPorTaller(String tallerId, Callback<List<Servicio>> callback) {
        getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                List<Servicio> filtrados = new ArrayList<>();
                if (tallerId != null) {
                    for (Servicio s : result) {
                        if (s.activo && tallerId.equals(s.tallerId)) filtrados.add(s);
                    }
                }
                callback.onSuccess(filtrados);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private void loadFromCache(Callback<List<Servicio>> callback, Throwable error) {
        ioExecutor.execute(() -> {
            try {
                List<ServicioEntity> cached = db.servicioDao().getAll();
                if (cached.isEmpty() && error != null) {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onError("Sin conexion y sin cache: " + error.getMessage()));
                } else {
                    List<Servicio> mapped = mapAll(cached);
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
                }
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private static List<Servicio> mapAll(List<ServicioEntity> entities) {
        List<Servicio> result = new ArrayList<>(entities.size());
        for (ServicioEntity e : entities) {
            Servicio servicio = new Servicio(e.id, e.nombre, e.descripcion, e.precio, e.duracion);
            servicio.tallerId = e.tallerId;
            servicio.categoria = e.categoria;
            servicio.fotoUrl = e.fotoUrl;
            servicio.activo = e.activo;
            result.add(servicio);
        }
        return result;
    }
}
