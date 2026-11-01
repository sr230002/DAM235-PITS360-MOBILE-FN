package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.util.PeticionUnica;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class CitaRepositoryImpl implements CitaRepository {

    private static final String CLAVE = "citas";

    private final Pits360Api api;
    private final AppDatabase db;
    private final TokenStore tokenStore;
    private final Executor ioExecutor;
    /** Solo para la marca de frescura; null en tests inyectados. */
    private final Context app;

    public CitaRepositoryImpl(Context context) {
        this(RetrofitClient.getInstance(context.getApplicationContext()).getApi(),
                AppDatabase.getInstance(context.getApplicationContext()),
                RetrofitClient.getInstance(context.getApplicationContext()).getTokenStore(),
                Executors.newSingleThreadExecutor(), context.getApplicationContext());
    }

    /** Inyectable para tests. */
    CitaRepositoryImpl(Pits360Api api, AppDatabase db, TokenStore tokenStore, Executor ioExecutor) {
        this(api, db, tokenStore, ioExecutor, null);
    }

    private CitaRepositoryImpl(Pits360Api api, AppDatabase db, TokenStore tokenStore,
                               Executor ioExecutor, Context app) {
        this.api = api;
        this.db = db;
        this.tokenStore = tokenStore;
        this.ioExecutor = ioExecutor;
        this.app = app;
    }

    @Override
    public void getCitas(Callback<List<Cita>> callback) {
        getCitasDeCache(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> cache) {
                if (!cache.isEmpty() && Timestamps.fresco(app, Timestamps.CITAS)) {
                    callback.onSuccess(cache);
                    return;
                }
                pedirCitas(callback);
            }

            @Override
            public void onError(String message) {
                pedirCitas(callback);
            }
        });
    }

    /** Snapshot de Room sin red: pintado inmediato. Lista vacia = no hay cache. */
    @Override
    public void getCitasDeCache(Callback<List<Cita>> callback) {
        ioExecutor.execute(() -> {
            try {
                List<Cita> mapped = mapAll(cacheDelUsuario());
                new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(
                        () -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private void pedirCitas(Callback<List<Cita>> callback) {
        // Marca de intento: un fallo de red tampoco repite el GET en cada visita.
        Timestamps.marcar(app, Timestamps.CITAS);
        PeticionUnica.ejecutar(CLAVE, callback, cb -> api.getCitas(null)
                .enqueue(new retrofit2.Callback<ApiResponse<List<CitaEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<CitaEntity>>> call,
                                           Response<ApiResponse<List<CitaEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                            List<CitaEntity> entities = response.body().data;
                            ioExecutor.execute(() -> {
                                try {
                                    db.citaDao().insertAll(entities);
                                    List<Cita> mapped = mapAll(entities);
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
                    public void onFailure(retrofit2.Call<ApiResponse<List<CitaEntity>>> call, Throwable t) {
                        loadFromCache(cb, t);
                    }
                }));
    }

    @Override
    public void crear(Cita cita, Callback<Cita> callback) {
        CitaEntity entity = new CitaEntity();
        entity.fecha = cita.fecha;
        entity.hora = cita.hora;
        entity.servicioId = cita.servicioId;
        // usuarioId y estado los pone el servidor (JWT + PROGRAMADA): null los omite en Gson.
        if (cita.vehiculo != null) entity.vehiculoId = cita.vehiculo.id;
        if (cita.taller != null) entity.tallerId = cita.taller.id;
        api.crearCita(entity)
                .enqueue(new retrofit2.Callback<ApiResponse<CitaEntity>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<CitaEntity>> call,
                                           Response<ApiResponse<CitaEntity>> response) {
                        if (response.code() == 409) {
                            callback.onError(SLOT_OCUPADO);
                            return;
                        }
                        ApiResponse<CitaEntity> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            CitaEntity data = envelope.data;
                            ioExecutor.execute(() -> {
                                // La cita ya existe en el servidor: un fallo de cache no la cancela.
                                try {
                                    db.citaDao().insert(data);
                                } catch (Exception ignored) {
                                }
                                // Room queda al dia: que la proxima consulta no repita el GET cacheado.
                                Timestamps.invalidar(app, Timestamps.CITAS);
                                Cita creada = map(data);
                                new Handler(Looper.getMainLooper())
                                        .post(() -> callback.onSuccess(creada));
                            });
                        } else if (envelope != null && envelope.message != null) {
                            callback.onError(envelope.message);
                        } else {
                            callback.onError("Error creando cita: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<CitaEntity>> call, Throwable t) {
                        callback.onError(SIN_CONEXION);
                    }
                });
    }

    @Override
    public void limpiarCache() {
        // La marca de frescura tambien cae: la proxima lista viene del servidor.
        Timestamps.invalidar(app, Timestamps.CITAS);
        ioExecutor.execute(() -> db.citaDao().deleteAll());
    }

    private void loadFromCache(Callback<List<Cita>> callback, Throwable error) {        ioExecutor.execute(() -> {
            try {
                List<CitaEntity> cached = cacheDelUsuario();
                if (cached.isEmpty() && error != null) {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onError("Sin conexion y sin cache: " + error.getMessage()));
                } else {
                    List<Cita> mapped = mapAll(cached);
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(mapped));
                }
            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    /**
     * Cache offline acotada al usuario actual: el cliente solo ve sus citas;
     * admin y tecnico ven todas (igual que el servidor). Sin sesion, nada.
     */
    private List<CitaEntity> cacheDelUsuario() {
        String usuarioId = tokenStore.getUserId();
        if (!tokenStore.hasSession() || usuarioId == null) {
            return new ArrayList<>();
        }
        if (tokenStore.isAdmin() || tokenStore.isTecnico()) return db.citaDao().getAll();
        return db.citaDao().getAllByUsuario(usuarioId);
    }

    private List<Cita> mapAll(List<CitaEntity> entities) {
        List<Cita> result = new ArrayList<>(entities.size());
        for (CitaEntity e : entities) {
            result.add(map(e));
        }
        return result;
    }

    private Cita map(CitaEntity e) {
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
        Cita cita = new Cita(e.id, e.fecha, e.hora, e.estado, vehiculo, taller);
        cita.usuarioId = e.usuarioId;
        cita.servicioId = e.servicioId;
        cita.estadoOrden = e.estadoOrden;
        cita.ordenId = e.ordenId;
        cita.clienteFotoUrl = e.clienteFotoUrl;
        if (e.servicioId != null) {
            ServicioEntity servicio = db.servicioDao().getById(e.servicioId);
            if (servicio != null) {
                cita.servicio = servicio.nombre;
                cita.precio = servicio.precio;
            }
        }
        return cita;
    }
}
