package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.util.PeticionUnica;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class OrdenRepositoryImpl implements OrdenRepository {

    private static final String CLAVE = "ordenes";

    private final Pits360Api api;
    private final AppDatabase db;
    private final TokenStore tokenStore;
    private final Executor ioExecutor;
    /** Solo para la marca de frescura; null en tests inyectados. */
    private final Context app;

    public OrdenRepositoryImpl(Context context) {
        this(RetrofitClient.getInstance(context).getApi(),
                AppDatabase.getInstance(context),
                RetrofitClient.getInstance(context).getTokenStore(),
                Executors.newSingleThreadExecutor(),
                context.getApplicationContext());
    }

    /** Inyectable para tests: API falsa, Room in-memory y sesion de prueba. */
    OrdenRepositoryImpl(Pits360Api api, AppDatabase db, TokenStore tokenStore, Executor ioExecutor) {
        this(api, db, tokenStore, ioExecutor, null);
    }

    private OrdenRepositoryImpl(Pits360Api api, AppDatabase db, TokenStore tokenStore,
                                Executor ioExecutor, Context app) {
        this.api = api;
        this.db = db;
        this.tokenStore = tokenStore;
        this.ioExecutor = ioExecutor;
        this.app = app;
    }

    @Override
    public void getOrdenes(Callback<List<Orden>> callback) {
        getOrdenesDeCache(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> cache) {
                if (!cache.isEmpty() && Timestamps.fresco(app, Timestamps.ORDENES)) {
                    callback.onSuccess(cache);
                    return;
                }
                pedirOrdenes(callback);
            }

            @Override
            public void onError(String message) {
                pedirOrdenes(callback);
            }
        });
    }

    /** Snapshot de Room sin red: pintado inmediato. Lista vacia = no hay cache. */
    @Override
    public void getOrdenesDeCache(Callback<List<Orden>> callback) {
        ioExecutor.execute(() -> {
            try {
                List<Orden> mapped = mapAll(cacheDelUsuario());
                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(
                        () -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private void pedirOrdenes(Callback<List<Orden>> callback) {
        // Marca de intento: un fallo de red tampoco repite el GET en cada visita.
        Timestamps.marcar(app, Timestamps.ORDENES);
        PeticionUnica.ejecutar(CLAVE, callback, cb -> api.getOrdenes()
                .enqueue(new retrofit2.Callback<ApiResponse<List<OrdenEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call,
                                           Response<ApiResponse<List<OrdenEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                            List<OrdenEntity> entities = response.body().data;
                            ioExecutor.execute(() -> {
                                try {
                                    // Pull = reemplazo: las ordenes borradas en el servidor salen de Room.
                                    db.runInTransaction(() -> {
                                        db.ordenDao().deleteAll();
                                        db.ordenDao().insertAll(entities);
                                    });
                                    List<Orden> mapped = mapAll(filtrarPorTaller(entities));
                                    new Handler(Looper.getMainLooper()).post(() -> cb.onSuccess(mapped));
                                } catch (Exception e) {
                                    new Handler(Looper.getMainLooper()).post(() -> cb.onError("Error de cache local: " + e.getMessage()));
                                }
                            });
                        } else {
                            loadFromCache(cb, null);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call, Throwable t) {
                        loadFromCache(cb, t);
                    }
                }));
    }

    @Override
    public void getOrden(String id, Callback<Orden> callback) {
        ioExecutor.execute(() -> {
            OrdenEntity entity = db.ordenDao().getById(id);
            if (entity != null) {
                Orden mapped = map(entity);
                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
            } else {
                // Sin cache: pide la lista (la API no expone GET /ordenes/{id}).
                getOrdenes(new Callback<List<Orden>>() {
                    @Override
                    public void onSuccess(List<Orden> result) {
                        for (Orden orden : result) {
                            if (orden.id != null && orden.id.equals(id)) {
                                callback.onSuccess(orden);
                                return;
                            }
                        }
                        callback.onError("Orden no encontrada: " + id);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onError("Orden no encontrada: " + id);
                    }
                });
            }
        });
    }

    @Override
    public void getOrdenesByVehiculo(String vehiculoId, Callback<List<Orden>> callback) {
        if (vehiculoId == null) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        api.getOrdenesByVehiculo(vehiculoId)
                .enqueue(new retrofit2.Callback<ApiResponse<List<OrdenEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call,
                                           Response<ApiResponse<List<OrdenEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().data != null) {
                            List<OrdenEntity> entities = response.body().data;
                            ioExecutor.execute(() -> {
                                try {
                                    db.ordenDao().insertAll(entities);
                                } catch (Exception ignored) {
                                    // Sin cache el conteo sigue siendo el de la respuesta.
                                }
                                List<Orden> mapped = mapAll(entities);
                                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
                            });
                        } else {
                            desdeRoom(vehiculoId, callback);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call,
                                          Throwable t) {
                        desdeRoom(vehiculoId, callback);
                    }
                });
    }

    /** Sin red: el conteo sale de la ultima copia en Room (vacia -> error). */
    private void desdeRoom(String vehiculoId, Callback<List<Orden>> callback) {
        ioExecutor.execute(() -> {
            List<OrdenEntity> cached;
            try {
                cached = db.ordenDao().getByVehiculo(vehiculoId);
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError(e.getMessage()));
                return;
            }
            List<Orden> mapped = mapAll(cached);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (mapped.isEmpty()) {
                    callback.onError("Sin ordenes en cache para el vehiculo: " + vehiculoId);
                } else {
                    callback.onSuccess(mapped);
                }
            });
        });
    }

    private void loadFromCache(Callback<List<Orden>> callback, Throwable error) {        ioExecutor.execute(() -> {
            try {
                List<OrdenEntity> cached = cacheDelUsuario();
                if (cached.isEmpty() && error != null) {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onError("Sin conexion y sin cache: " + error.getMessage()));
                } else {
                    List<Orden> mapped = mapAll(cached);
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
                }
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    /**
     * Cache offline acotada al usuario actual: cliente ve sus ordenes, tecnico las
     * asignadas, admin todas. Sin sesion no se sirve nada (evita fuga entre usuarios).
     */
    private List<OrdenEntity> cacheDelUsuario() {
        String usuarioId = tokenStore.getUserId();
        if (!tokenStore.hasSession() || usuarioId == null) {
            return new ArrayList<>();
        }
        if (tokenStore.isAdmin()) return filtrarPorTaller(db.ordenDao().getAll());
        if (tokenStore.isTecnico()) return db.ordenDao().getAllByTecnico(usuarioId);
        return db.ordenDao().getAllByUsuario(usuarioId);
    }

    /** Admin con taller asignado (scoped): solo ve las ordenes de su taller. */
    private List<OrdenEntity> filtrarPorTaller(List<OrdenEntity> ordenes) {
        String tallerId = tokenStore.isAdmin() ? tokenStore.getTallerId() : null;
        if (tallerId == null) return ordenes;
        List<OrdenEntity> propias = new ArrayList<>();
        for (OrdenEntity orden : ordenes) {
            if (tallerId.equals(orden.tallerId)) propias.add(orden);
        }
        return propias;
    }

    private List<Orden> mapAll(List<OrdenEntity> entities) {
        List<Orden> result = new ArrayList<>(entities.size());
        for (OrdenEntity e : entities) {
            result.add(map(e));
        }
        return result;
    }

    private Orden map(OrdenEntity e) {
        Vehiculo vehiculo = null;
        if (e.vehiculoId != null) {
            VehiculoEntity ve = db.vehiculoDao().getById(e.vehiculoId);
            if (ve != null) {
                vehiculo = new Vehiculo(ve.id, ve.placa, ve.marca, ve.modelo, ve.anio, ve.kilometraje);
            }
        }
        Taller taller = null;
        if (e.tallerId != null) {
            TallerEntity te = db.tallerDao().getById(e.tallerId);
            if (te != null) {
                taller = new Taller(te.id, te.nombre, te.direccion, te.telefono, te.rating);
            }
        }
        Orden o = new Orden(e.id, e.numero, e.estado, vehiculo, taller, e.fecha, e.total);
        o.tecnicoId = e.tecnicoId;
        o.tallerId = e.tallerId;
        o.usuarioId = e.usuarioId;
        o.vehiculoId = e.vehiculoId;
        o.servicioId = e.servicioId;
        o.citaId = e.citaId;
        o.nota = e.nota;
        o.trabajos = e.trabajos;
        if ((o.trabajos == null || o.trabajos.isEmpty()) && e.servicioId != null) {
            ServicioEntity servicio = db.servicioDao().getById(e.servicioId);
            if (servicio != null) o.trabajos = servicio.nombre;
        }
        o.metodoPago = e.metodoPago;
        o.avance = e.avance;
        return o;
    }
}
