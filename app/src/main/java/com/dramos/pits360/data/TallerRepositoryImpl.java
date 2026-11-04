package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.util.PeticionUnica;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.Taller;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class TallerRepositoryImpl implements TallerRepository {

    private static final String CLAVE = "talleres";

    private final RetrofitClient retrofitClient;
    private final AppDatabase db;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();
    private final Context app;

    public TallerRepositoryImpl(Context context) {
        Context app = context.getApplicationContext();
        this.app = app;
        this.retrofitClient = RetrofitClient.getInstance(app);
        this.db = AppDatabase.getInstance(app);
    }

    @Override
    public void getTalleres(Callback<List<Taller>> callback) {
        getTalleresDeCache(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> cache) {
                if (!cache.isEmpty() && Timestamps.fresco(app, Timestamps.TALLERES)) {
                    callback.onSuccess(cache);
                    return;
                }
                pedirTalleres(callback);
            }

            @Override
            public void onError(String message) {
                pedirTalleres(callback);
            }
        });
    }

    /** Snapshot de Room sin red: pintado inmediato. Lista vacia = no hay cache. */
    @Override
    public void getTalleresDeCache(Callback<List<Taller>> callback) {
        ioExecutor.execute(() -> {
            try {
                List<Taller> mapped = mapAll(db.tallerDao().getAll());
                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(
                        () -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private void pedirTalleres(Callback<List<Taller>> callback) {
        // Marca de intento: un fallo de red tampoco repite el GET en cada visita.
        Timestamps.marcar(app, Timestamps.TALLERES);
        PeticionUnica.ejecutar(CLAVE, callback, cb -> retrofitClient.getApi().getTalleres()
                .enqueue(new retrofit2.Callback<ApiResponse<List<TallerEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<TallerEntity>>> call,
                                           Response<ApiResponse<List<TallerEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                            List<TallerEntity> entities = response.body().data;
                            ioExecutor.execute(() -> {
                                try {
                                    // Pull = reemplazo: los talleres borrados en el servidor salen de Room.
                                    db.runInTransaction(() -> {
                                        db.tallerDao().deleteAll();
                                        db.tallerDao().insertAll(entities);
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
                    public void onFailure(retrofit2.Call<ApiResponse<List<TallerEntity>>> call, Throwable t) {
                        loadFromCache(cb, t);
                    }
                }));
    }

    private void loadFromCache(Callback<List<Taller>> callback, Throwable error) {
        ioExecutor.execute(() -> {
            try {
                List<TallerEntity> cached = db.tallerDao().getAll();
                if (cached.isEmpty() && error != null) {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onError("Sin conexion y sin cache: " + error.getMessage()));
                } else {
                    List<Taller> mapped = mapAll(cached);
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
                }
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private static List<Taller> mapAll(List<TallerEntity> entities) {
        List<Taller> result = new ArrayList<>(entities.size());
        for (TallerEntity e : entities) {
            Taller taller = new Taller(e.id, e.nombre, e.direccion, e.telefono,
                    e.rating, e.latitud, e.longitud);
            taller.fotoUrl = e.fotoUrl;
            taller.descripcion = e.descripcion;
            taller.ciudad = e.ciudad;
            taller.activo = e.activo;
            result.add(taller);
        }
        return result;
    }
}
