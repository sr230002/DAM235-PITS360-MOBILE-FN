package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.data.util.PeticionUnica;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.Vehiculo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class VehiculoRepositoryImpl implements VehiculoRepository {

    private static final String CLAVE = "vehiculos";

    private final Pits360Api api;
    private final AppDatabase db;
    private final SyncRepository sync;
    private final TokenStore tokenStore;
    private final Executor ioExecutor;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Solo para la marca de frescura; null en tests inyectados. */
    private final Context app;

    public VehiculoRepositoryImpl(Context context) {
        Context app = context.getApplicationContext();
        this.app = app;
        RetrofitClient client = RetrofitClient.getInstance(app);
        this.api = client.getApi();
        this.db = AppDatabase.getInstance(app);
        this.sync = SyncRepository.getInstance(app);
        this.tokenStore = client.getTokenStore();
        this.ioExecutor = Executors.newSingleThreadExecutor();
    }

    /** Inyectable para tests: API falsa, Room in-memory y sesion de prueba. */
    VehiculoRepositoryImpl(Pits360Api api, AppDatabase db, SyncRepository sync,
                           TokenStore tokenStore, Executor ioExecutor) {
        this.api = api;
        this.db = db;
        this.sync = sync;
        this.tokenStore = tokenStore;
        this.ioExecutor = ioExecutor;
        this.app = null;
    }

    /**
     * Room primero: si hay cache y es reciente (&lt; 60 s) no se toca la red.
     * Con cache vieja se pinta igual de rapido desde la pantalla y aqui se refresca.
     */
    @Override
    public void getVehiculos(Callback<List<Vehiculo>> callback) {
        getVehiculosDeCache(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> cache) {
                if (!cache.isEmpty() && Timestamps.fresco(app, Timestamps.VEHICULOS)) {
                    callback.onSuccess(cache);
                    return;
                }
                pedirVehiculos(callback);
            }

            @Override
            public void onError(String message) {
                pedirVehiculos(callback);
            }
        });
    }

    /** Snapshot de Room sin red: pintado inmediato. Lista vacia = no hay cache. */
    @Override
    public void getVehiculosDeCache(Callback<List<Vehiculo>> callback) {
        ioExecutor.execute(() -> {
            try {
                List<Vehiculo> lista = mapAll(cacheDelUsuario());
                main.post(() -> callback.onSuccess(lista));
            } catch (Exception e) {
                main.post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    private void pedirVehiculos(Callback<List<Vehiculo>> callback) {
        // Se marca el intento, no solo el exito: un fallo de red tampoco debe
        // repetir el GET en cada visita a la pantalla.
        Timestamps.marcar(app, Timestamps.VEHICULOS);
        PeticionUnica.ejecutar(CLAVE, callback, cb -> api.getVehiculos()
                .enqueue(new retrofit2.Callback<ApiResponse<List<VehiculoEntity>>>() {
                    @Override
                    public void onResponse(retrofit2.Call<ApiResponse<List<VehiculoEntity>>> call,
                                           Response<ApiResponse<List<VehiculoEntity>>> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().data != null) {
                            cacheEntities(response.body().data);
                            // Room es la fuente de verdad: refleja la cache + los cambios
                            // locales que aun no llegaron al servidor.
                            ioExecutor.execute(() -> {
                                List<VehiculoEntity> guardadas = cacheDelUsuario();
                                List<Vehiculo> lista = guardadas.isEmpty()
                                        ? mapAll(response.body().data) : mapAll(guardadas);
                                main.post(() -> cb.onSuccess(lista));
                            });
                        } else {
                            loadFromCache(cb, null);
                        }
                    }

                    @Override
                    public void onFailure(retrofit2.Call<ApiResponse<List<VehiculoEntity>>> call, Throwable t) {
                        // Offline: servir desde cache Room
                        loadFromCache(cb, t);
                    }
                }));
    }

    @Override
    public void crear(Vehiculo vehiculo, Callback<Vehiculo> callback) {
        // Id local: el vehiculo existe en el dispositivo aunque el API aun no lo sepa.
        String id = (vehiculo.id != null && !vehiculo.id.isEmpty())
                ? vehiculo.id : UUID.randomUUID().toString();
        VehiculoEntity entity = new VehiculoEntity(id, vehiculo.placa, vehiculo.marca,
                vehiculo.modelo, vehiculo.anio, vehiculo.kilometraje,
                VehiculoEntity.PENDING_CREATE, System.currentTimeMillis());
        entity.combustible = vehiculo.combustible;
        entity.vin = vehiculo.vin;
        entity.usuarioId = tokenStore.getUserId();
        ioExecutor.execute(() -> {
            db.vehiculoDao().insert(entity);
            if (!sync.isOnline()) {
                // Sin red: queda PENDING_CREATE y lo sube el worker de sincronizacion.
                main.post(() -> callback.onSuccess(map(entity)));
                return;
            }
            SyncRepository.ResultadoPush r = sync.pushVehiculo(entity);
            if (r.isOk()) {
                main.post(() -> callback.onSuccess(map(r.entidad)));
            } else {
                main.post(() -> callback.onError(r.error));
            }
        });
    }

    @Override
    public void actualizar(Vehiculo vehiculo, Callback<Vehiculo> callback) {
        if (vehiculo == null || vehiculo.id == null || vehiculo.id.isEmpty()) {
            callback.onError("Vehiculo sin id: no se puede actualizar");
            return;
        }
        ioExecutor.execute(() -> {
            VehiculoEntity actual = db.vehiculoDao().getById(vehiculo.id);
            String placa = (vehiculo.placa != null && !vehiculo.placa.isEmpty())
                    ? vehiculo.placa : (actual != null ? actual.placa : null);
            // La foto NO se toca al editar la ficha o el km: se conserva la de la fila.
            String fotoUrl = actual != null ? actual.fotoUrl : null;
            String fotoLocalPath = actual != null ? actual.fotoLocalPath : null;
            // Si la fila aun no se habia subido, sigue siendo un alta: PUT daria 404.
            String estado = (actual != null && VehiculoEntity.PENDING_CREATE.equals(actual.estadoSincronizacion))
                    ? VehiculoEntity.PENDING_CREATE
                    : VehiculoEntity.PENDING_UPDATE;
            VehiculoEntity entity = new VehiculoEntity(vehiculo.id, placa, vehiculo.marca,
                    vehiculo.modelo, vehiculo.anio, vehiculo.kilometraje,
                    estado, System.currentTimeMillis(), fotoUrl, fotoLocalPath);
            // Editar la ficha no borra combustible ni VIN si no vienen en el objeto.
            entity.combustible = vehiculo.combustible != null ? vehiculo.combustible
                    : (actual != null ? actual.combustible : null);
            entity.vin = vehiculo.vin != null ? vehiculo.vin
                    : (actual != null ? actual.vin : null);
            // El dueño no se reescribe al editar la ficha.
            entity.usuarioId = actual != null ? actual.usuarioId : tokenStore.getUserId();
            // insert con REPLACE hace de upsert (tambien crea la fila si no estaba).
            db.vehiculoDao().insert(entity);
            if (!sync.isOnline()) {
                main.post(() -> callback.onSuccess(map(entity)));
                return;
            }
            SyncRepository.ResultadoPush r = sync.pushVehiculo(entity);
            if (r.isOk()) {
                main.post(() -> callback.onSuccess(map(r.entidad)));
            } else {
                main.post(() -> callback.onError(r.error));
            }
        });
    }

    /**
     * Actualiza SOLO la foto del vehiculo; el resto de la fila se conserva.
     * Si solo cambia la ruta local no se sube nada al API (el servidor no ve
     * archivos locales): la fila no queda pendiente. Si cambia la url remota,
     * la fila queda PENDING_UPDATE y se sube al API.
     */
    public void actualizarFoto(String id, String fotoUrl, String fotoLocalPath,
                                Callback<Vehiculo> callback) {
        if (id == null || id.isEmpty()) {
            callback.onError("Vehiculo sin id: no se puede actualizar la foto");
            return;
        }
        ioExecutor.execute(() -> {
            VehiculoEntity actual = db.vehiculoDao().getById(id);
            if (actual == null) {
                main.post(() -> callback.onError("Vehiculo no encontrado: " + id));
                return;
            }
            String estado = actual.estadoSincronizacion;
            if (fotoUrl != null) {
                estado = VehiculoEntity.PENDING_CREATE.equals(actual.estadoSincronizacion)
                        ? VehiculoEntity.PENDING_CREATE
                        : VehiculoEntity.PENDING_UPDATE;
            }
            VehiculoEntity entity = new VehiculoEntity(actual.id, actual.placa, actual.marca,
                    actual.modelo, actual.anio, actual.kilometraje, estado,
                    System.currentTimeMillis(),
                    fotoUrl != null ? fotoUrl : actual.fotoUrl,
                    fotoLocalPath != null ? fotoLocalPath : actual.fotoLocalPath);
            entity.usuarioId = actual.usuarioId;
            entity.combustible = actual.combustible;
            entity.vin = actual.vin;
            db.vehiculoDao().insert(entity);
            if (fotoUrl == null) {
                // Solo ruta local: no hay nada que mandar al servidor.
                main.post(() -> callback.onSuccess(map(entity)));
                return;
            }
            if (!sync.isOnline()) {
                // Sin red: la url remota queda pendiente y la sube el worker.
                main.post(() -> callback.onSuccess(map(entity)));
                return;
            }
            SyncRepository.ResultadoPush r = sync.pushVehiculo(entity);
            if (r.isOk()) {
                main.post(() -> callback.onSuccess(map(r.entidad)));
            } else {
                main.post(() -> callback.onError(r.error));
            }
        });
    }

    /** Fila completa del vehiculo (incluye fotoUrl y fotoLocalPath). */
    public void getVehiculoEntity(String id, Callback<VehiculoEntity> callback) {
        ioExecutor.execute(() -> {
            VehiculoEntity entity = db.vehiculoDao().getById(id);
            if (entity != null) {
                main.post(() -> callback.onSuccess(entity));
            } else {
                main.post(() -> callback.onError("Vehiculo no encontrado: " + id));
            }
        });
    }

    @Override
    public void eliminar(String id, Callback<Void> callback) {
        if (id == null || id.isEmpty()) {
            callback.onError("Vehiculo sin id: no se puede eliminar");
            return;
        }
        ioExecutor.execute(() -> {
            VehiculoEntity actual = db.vehiculoDao().getById(id);
            if (actual == null) {
                main.post(() -> callback.onError("Vehiculo no encontrado: " + id));
                return;
            }
            actual.estadoSincronizacion = VehiculoEntity.PENDING_DELETE;
            actual.actualizadoEn = System.currentTimeMillis();
            db.vehiculoDao().update(actual);
            if (!sync.isOnline()) {
                // Sin red: la tumba (PENDING_DELETE) la sube el worker.
                main.post(() -> callback.onSuccess(null));
                return;
            }
            SyncRepository.ResultadoPush r = sync.pushVehiculo(actual);
            if (r.isOk()) {
                main.post(() -> callback.onSuccess(null));
            } else {
                main.post(() -> callback.onError(r.error));
            }
        });
    }

    @Override
    public int contarPendientes() {
        return db.vehiculoDao().countPendientes();
    }

    @Override
    public void subirPendientes(Callback<Integer> callback) {
        ioExecutor.execute(() -> {
            int subidos = sync.pushPendingChanges();
            main.post(() -> callback.onSuccess(subidos));
        });
    }

    @Override
    public void getVehiculo(String id, Callback<Vehiculo> callback) {
        ioExecutor.execute(() -> {
            VehiculoEntity entity = db.vehiculoDao().getById(id);
            if (entity != null) {
                Vehiculo mapped = map(entity);
                main.post(() -> callback.onSuccess(mapped));
            } else {
                main.post(() -> callback.onError("Vehiculo no encontrado: " + id));
            }
        });
    }

    private void cacheEntities(List<VehiculoEntity> entities) {
        ioExecutor.execute(() -> {
            try {
                // Los ids con cambios locales pendientes no se pisan: el pull no puede
                // deshacer una edicion que aun no subio al servidor.
                Set<String> pendientes = idsPendientes();
                List<VehiculoEntity> aGuardar = new ArrayList<>(entities.size());
                for (VehiculoEntity e : entities) {
                    // Gson no ejecuta inicializadores ni garantiza columnas NOT NULL.
                    e.sanear(usuarioPorDefecto());
                    if (!pendientes.contains(e.id)) aGuardar.add(e);
                }
                db.vehiculoDao().insertAll(aGuardar);
            } catch (Exception e) {
                // fire-and-forget: sin callback disponible
            }
        });
    }

    private Set<String> idsPendientes() {
        Set<String> ids = new HashSet<>();
        for (VehiculoEntity p : db.vehiculoDao().getPendientes()) {
            ids.add(p.id);
        }
        return ids;
    }

    private void loadFromCache(Callback<List<Vehiculo>> callback, Throwable error) {
        ioExecutor.execute(() -> {
            try {
                List<VehiculoEntity> cached = cacheDelUsuario();
                if (cached.isEmpty() && error != null) {
                    main.post(() -> callback.onError("Sin conexion y sin cache: " + error.getMessage()));
                } else {
                    List<Vehiculo> mapped = mapAll(cached);
                    main.post(() -> callback.onSuccess(mapped));
                }
            } catch (Exception e) {
                main.post(() -> callback.onError("Error de cache local: " + e.getMessage()));
            }
        });
    }

    /**
     * Cache offline acotada al usuario actual: el cliente solo ve sus vehiculos;
     * admin y tecnico ven todos (igual que el servidor). Sin sesion, nada.
     */
    private List<VehiculoEntity> cacheDelUsuario() {
        String usuarioId = tokenStore.getUserId();
        if (!tokenStore.hasSession() || usuarioId == null) {
            return new ArrayList<>();
        }
        if (tokenStore.isAdmin() || tokenStore.isTecnico()) return db.vehiculoDao().getAll();
        return db.vehiculoDao().getAllByUsuario(usuarioId);
    }

    /** Dueño de los vehiculos que llegan del servidor sin usuarioId. */
    private String usuarioPorDefecto() {
        return tokenStore.isAdmin() || tokenStore.isTecnico() ? null : tokenStore.getUserId();
    }

    private static List<Vehiculo> mapAll(List<VehiculoEntity> entities) {
        List<Vehiculo> result = new ArrayList<>(entities.size());
        for (VehiculoEntity e : entities) {
            result.add(map(e));
        }
        return result;
    }

    private static Vehiculo map(VehiculoEntity e) {
        Vehiculo v = new Vehiculo(e.id, e.placa, e.marca, e.modelo, e.anio, e.kilometraje);
        v.combustible = e.combustible;
        v.vin = e.vin;
        return v;
    }
}
