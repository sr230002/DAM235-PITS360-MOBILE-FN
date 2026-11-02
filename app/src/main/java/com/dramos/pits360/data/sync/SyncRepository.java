package com.dramos.pits360.data.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.model.OrdenEvento;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import retrofit2.Response;

public class SyncRepository {

    private static volatile SyncRepository instance;

    private final Pits360Api api;
    private final AppDatabase db;
    private final SyncStatus status;
    private final ConnectivityManager connectivityManager;
    private final TokenStore tokenStore;
    private final AdminCatalogoRepository adminCatalogo;
    private final OrdenWorkflowRepository workflow;
    private final Executor ioExecutor = Executors.newSingleThreadExecutor();
    /** Marca de frescura de lo que escribe el pull; null en tests inyectados. */
    private final Context app;
    /** Solo en tests: sustituye el estado real de red. */
    private final Boolean onlineForzado;

    private final Deque<PendingChange> pendingQueue = new ArrayDeque<>();

    private SyncRepository(Context context) {
        RetrofitClient client = RetrofitClient.getInstance(context);
        this.app = context.getApplicationContext();
        this.api = client.getApi();
        this.db = AppDatabase.getInstance(context);
        this.status = SyncStatus.getInstance();
        this.connectivityManager = (ConnectivityManager)
                context.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        this.tokenStore = client.getTokenStore();
        this.adminCatalogo = new AdminCatalogoRepositoryImpl(
                context.getApplicationContext());
        this.workflow = new OrdenWorkflowRepositoryImpl(context.getApplicationContext());
        this.onlineForzado = null;
    }

    /** Inyectable para tests: API falsa, Room in-memory, sin red real. */
    SyncRepository(Pits360Api api, AppDatabase db, TokenStore tokenStore,
                   AdminCatalogoRepository adminCatalogo, OrdenWorkflowRepository workflow,
                   boolean online) {
        this.api = api;
        this.db = db;
        this.app = null;
        this.status = SyncStatus.getInstance();
        this.connectivityManager = null;
        this.tokenStore = tokenStore;
        this.adminCatalogo = adminCatalogo;
        this.workflow = workflow;
        this.onlineForzado = online;
    }

    public static SyncRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (SyncRepository.class) {
                if (instance == null) {
                    instance = new SyncRepository(context);
                }
            }
        }
        return instance;
    }

    public SyncStatus getSyncStatus() {
        return status;
    }

    public boolean isOnline() {
        if (onlineForzado != null) {
            return onlineForzado;
        }
        if (connectivityManager == null) {
            return false;
        }
        Network network = connectivityManager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    /**
     * Guarda un cambio localmente en la queue offline.
     * Se sincroniza cuando haya red (syncAll).
     */
    public void enqueueChange(String entityType, String entityId) {
        synchronized (pendingQueue) {
            pendingQueue.add(new PendingChange(entityType, entityId));
        }
        status.setPending(pendingQueue.size());
    }

    /**
     * Sincronizacion bidireccional:
     * 1. Pull: descarga vehiculos, ordenes, citas, talleres y servicios del servidor -> Room.
     * 2. Push: sube los cambios locales pendientes de vehiculos (Room -> API).
     */
    public void syncAll() {
        if (tokenStore.getToken() == null) {
            status.setState(SyncStatus.State.SYNCED);
            return;
        }
        if (!isOnline()) {
            status.setState(SyncStatus.State.OFFLINE);
            return;
        }
        status.setState(SyncStatus.State.SYNCING);
        syncVehiculos();
    }

    private void syncVehiculos() {
        api.getVehiculos().enqueue(new retrofit2.Callback<ApiResponse<List<VehiculoEntity>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<VehiculoEntity>>> call,
                                   Response<ApiResponse<List<VehiculoEntity>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    status.setState(SyncStatus.State.ERROR);
                    return;
                }
                cacheVehiculos(response.body().data);
                syncOrdenes();
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<VehiculoEntity>>> call, Throwable t) {
                status.setState(SyncStatus.State.ERROR);
            }
        });
    }

    private void syncOrdenes() {
        api.getOrdenes().enqueue(new retrofit2.Callback<ApiResponse<List<OrdenEntity>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call,
                                   Response<ApiResponse<List<OrdenEntity>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    status.setState(SyncStatus.State.ERROR);
                    return;
                }
                cacheOrdenes(response.body().data);
                syncCitas();
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<OrdenEntity>>> call, Throwable t) {
                status.setState(SyncStatus.State.ERROR);
            }
        });
    }

    private void syncCitas() {
        api.getCitas(null).enqueue(new retrofit2.Callback<ApiResponse<List<CitaEntity>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<CitaEntity>>> call,
                                   Response<ApiResponse<List<CitaEntity>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    status.setState(SyncStatus.State.ERROR);
                    return;
                }
                cacheCitas(response.body().data);
                syncTalleres();
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<CitaEntity>>> call, Throwable t) {
                status.setState(SyncStatus.State.ERROR);
            }
        });
    }

    private void syncTalleres() {
        api.getTalleres().enqueue(new retrofit2.Callback<ApiResponse<List<TallerEntity>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<TallerEntity>>> call,
                                   Response<ApiResponse<List<TallerEntity>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    status.setState(SyncStatus.State.ERROR);
                    return;
                }
                cacheTalleres(response.body().data);
                syncServicios();
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<TallerEntity>>> call, Throwable t) {
                status.setState(SyncStatus.State.ERROR);
            }
        });
    }

    private void syncServicios() {
        api.getServicios().enqueue(new retrofit2.Callback<ApiResponse<List<ServicioEntity>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<ServicioEntity>>> call,
                                   Response<ApiResponse<List<ServicioEntity>>> response) {
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    status.setState(SyncStatus.State.ERROR);
                    return;
                }
                cacheServicios(response.body().data);
                syncCatalogo();
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<ServicioEntity>>> call, Throwable t) {
                status.setState(SyncStatus.State.ERROR);
            }
        });
    }

    /**
     * Pull del catalogo admin por taller (horarios y tecnicos).
     * Horarios y GET /usuarios son solo ADMIN: para cliente y tecnico se omite el
     * paso entero (un 403 ahi no debe marcar el sync como ERROR).
     * Si una llamada falla no se borra nada: el repositorio solo escribe en
     * Room cuando la respuesta es correcta.
     */
    private void syncCatalogo() {
        if (!tokenStore.isAdmin()) {
            syncEventos();
            return;
        }
        ioExecutor.execute(() -> {
            List<TallerEntity> talleres = db.tallerDao().getAll();
            if (talleres.isEmpty()) {
                syncEventos();
                return;
            }
            AtomicInteger pendientes = new AtomicInteger(talleres.size() * 2);
            AtomicBoolean fallo = new AtomicBoolean(false);
            for (TallerEntity taller : talleres) {
                adminCatalogo.listarHorarios(taller.id, new Callback<List<HorarioDto>>() {
                    @Override
                    public void onSuccess(List<HorarioDto> resultado) {
                        avanzarSyncCatalogo(pendientes, fallo, false);
                    }

                    @Override
                    public void onError(String message) {
                        avanzarSyncCatalogo(pendientes, fallo, true);
                    }
                });
                adminCatalogo.listarTecnicos(taller.id, new Callback<List<TecnicoEntity>>() {
                    @Override
                    public void onSuccess(List<TecnicoEntity> resultado) {
                        avanzarSyncCatalogo(pendientes, fallo, false);
                    }

                    @Override
                    public void onError(String message) {
                        avanzarSyncCatalogo(pendientes, fallo, true);
                    }
                });
            }
        });
    }

    private void avanzarSyncCatalogo(AtomicInteger pendientes, AtomicBoolean fallo, boolean error) {
        if (error) {
            fallo.set(true);
        }
        if (pendientes.decrementAndGet() == 0) {
            if (fallo.get()) {
                terminarSync(true);
            } else {
                syncEventos();
            }
        }
    }

    /**
     * Pull de eventos de las ordenes locales (tope 20). Si una llamada falla se
     * marca el sync como error pero no se borra ningun evento cacheado.
     */
    private void syncEventos() {
        ioExecutor.execute(() -> {
            List<OrdenEntity> ordenes = ordenesDelUsuario();
            int total = Math.min(ordenes.size(), 20);
            if (total == 0) {
                terminarSync(false);
                return;
            }
            AtomicInteger pendientes = new AtomicInteger(total);
            AtomicBoolean fallo = new AtomicBoolean(false);
            for (int i = 0; i < total; i++) {
                String ordenId = ordenes.get(i).id;
                workflow.eventos(ordenId, new Callback<List<OrdenEvento>>() {
                    @Override
                    public void onSuccess(List<OrdenEvento> result) {
                        avanzarSyncEventos(pendientes, fallo, false);
                    }

                    @Override
                    public void onError(String message) {
                        avanzarSyncEventos(pendientes, fallo, true);
                    }
                });
            }
        });
    }

    /**
     * Ordenes que la sesion puede leer (mismas reglas que el servidor), para no pedir
     * eventos de ordenes ajenas que quedaron en cache de otra sesion.
     */
    private List<OrdenEntity> ordenesDelUsuario() {
        String usuarioId = tokenStore.getUserId();
        if (!tokenStore.hasSession() || usuarioId == null) {
            return new ArrayList<>();
        }
        if (tokenStore.isAdmin()) return db.ordenDao().getAll();
        if (tokenStore.isTecnico()) return db.ordenDao().getAllByTecnico(usuarioId);
        return db.ordenDao().getAllByUsuario(usuarioId);
    }

    private void avanzarSyncEventos(AtomicInteger pendientes, AtomicBoolean fallo, boolean error) {
        if (error) {
            fallo.set(true);
        }
        if (pendientes.decrementAndGet() == 0) {
            terminarSync(fallo.get());
        }
    }

    private void terminarSync(boolean fallo) {
        if (fallo) {
            status.setState(SyncStatus.State.ERROR);
            return;
        }
        // El push es bloqueante (HTTP + Room): nunca en el hilo principal.
        ioExecutor.execute(() -> {
            pushPendingChanges();
            tokenStore.saveLastSync(System.currentTimeMillis());
            status.setState(SyncStatus.State.SYNCED);
        });
    }

    /**
     * Sube al API los cambios locales pendientes de vehiculos.
     * Bloqueante (HTTP + Room): llamar fuera del hilo principal.
     *
     * @return cuantos cambios se subieron.
     */
    public synchronized int pushPendingChanges() {
        List<VehiculoEntity> pendientes = db.vehiculoDao().getPendientes();
        int subidos = 0;
        for (VehiculoEntity e : pendientes) {
            if (pushVehiculo(e).isOk()) {
                subidos++;
            }
        }
        status.setPending(db.vehiculoDao().countPendientes());
        return subidos;
    }

    /**
     * Sube un cambio pendiente de vehiculo y actualiza Room segun el resultado:
     * PENDING_CREATE -&gt; POST, PENDING_UPDATE -&gt; PUT, PENDING_DELETE -&gt; DELETE.
     * Bloqueante: llamar fuera del hilo principal.
     */
    public ResultadoPush pushVehiculo(VehiculoEntity e) {
        if (e == null || e.id == null) {
            return ResultadoPush.error("Vehiculo sin id");
        }
        try {
            if (VehiculoEntity.PENDING_DELETE.equals(e.estadoSincronizacion)) {
                Response<ApiResponse<Boolean>> r = api.eliminarVehiculo(e.id).execute();
                // 404 = el servidor ya lo borro: el borrado local se completa igual.
                if (!r.isSuccessful() && r.code() != 404) {
                    return ResultadoPush.error("Error eliminando vehiculo: " + r.code());
                }
                db.vehiculoDao().delete(e.id);
                return ResultadoPush.ok(e);
            }
            if (VehiculoEntity.PENDING_CREATE.equals(e.estadoSincronizacion)) {
                Response<ApiResponse<VehiculoEntity>> r = api.crearVehiculo(payload(e)).execute();
                return confirmarCreado(e, r);
            }
            Response<ApiResponse<VehiculoEntity>> r = api.actualizarVehiculo(e.id, payload(e)).execute();
            return confirmarActualizado(e, r);
        } catch (Exception ex) {
            return ResultadoPush.error("Error de red: " + ex.getMessage());
        }
    }

    /** Cambios locales pendientes de subir. Bloqueante: llamar fuera del hilo principal. */
    public int contarPendientes() {
        return db.vehiculoDao().countPendientes();
    }

    private ResultadoPush confirmarCreado(VehiculoEntity local,
                                          Response<ApiResponse<VehiculoEntity>> response) {
        if (!response.isSuccessful()) {
            return ResultadoPush.error(mensaje(response, "Error creando vehiculo"));
        }
        VehiculoEntity servidor = response.body() != null ? response.body().data : null;
        if (servidor == null || servidor.id == null) {
            marcarSynced(local);
            return ResultadoPush.ok(local);
        }
        if (servidor.id.equals(local.id)) {
            marcarSynced(local);
            return ResultadoPush.ok(local);
        }
        // El backend genero otro id: la fila local se reemplaza por la del servidor.
        db.vehiculoDao().delete(local.id);
        servidor.estadoSincronizacion = VehiculoEntity.SYNCED;
        servidor.actualizadoEn = System.currentTimeMillis();
        // Si el servidor aun no expone estos campos, no se pierde lo que capturo el form.
        if (servidor.combustible == null) servidor.combustible = local.combustible;
        if (servidor.vin == null) servidor.vin = local.vin;
        db.vehiculoDao().insert(servidor);
        return ResultadoPush.ok(servidor);
    }

    private ResultadoPush confirmarActualizado(VehiculoEntity local,
                                                Response<ApiResponse<VehiculoEntity>> response) {
        if (!response.isSuccessful()) {
            return ResultadoPush.error(mensaje(response, "Error actualizando vehiculo"));
        }
        marcarSynced(local);
        return ResultadoPush.ok(local);
    }

    private void marcarSynced(VehiculoEntity e) {
        e.estadoSincronizacion = VehiculoEntity.SYNCED;
        e.actualizadoEn = System.currentTimeMillis();
        db.vehiculoDao().update(e);
    }

    /** Copia sin los campos locales de sincronizacion: al API solo van los datos del vehiculo. */
    private static VehiculoEntity payload(VehiculoEntity e) {
        // La foto remota si viaja al API; la ruta local es solo del dispositivo.
        VehiculoEntity payload = new VehiculoEntity(e.id, e.placa, e.marca, e.modelo, e.anio,
                e.kilometraje, VehiculoEntity.SYNCED, 0L, e.fotoUrl, null);
        payload.usuarioId = e.usuarioId;
        payload.combustible = e.combustible;
        payload.vin = e.vin;
        return payload;
    }

    private static String mensaje(Response<ApiResponse<VehiculoEntity>> response, String fallback) {
        ApiResponse<VehiculoEntity> envelope = response.body();
        if (envelope != null && envelope.message != null && !envelope.message.isEmpty()) {
            return envelope.message;
        }
        return fallback + ": " + response.code();
    }

    private void cacheVehiculos(List<VehiculoEntity> data) {
        ioExecutor.execute(() -> {
            if (data == null) {
                return;
            }
            // El pull no pisa los cambios locales pendientes: una edicion o una
            // eliminacion sin subir no puede deshacerse con la copia del servidor.
            Set<String> pendientes = new HashSet<>();
            for (VehiculoEntity p : db.vehiculoDao().getPendientes()) {
                pendientes.add(p.id);
            }
            List<VehiculoEntity> aGuardar = new ArrayList<>(data.size());
            for (VehiculoEntity e : data) {
                // Dueño: el del servidor; si no llega, el del usuario actual (cliente).
                e.sanear(tokenStore.isAdmin() || tokenStore.isTecnico()
                        ? null : tokenStore.getUserId());
                if (!pendientes.contains(e.id)) aGuardar.add(e);
            }
            db.vehiculoDao().insertAll(aGuardar);
            // El pull acaba de traer datos frescos: las pantallas no deben repetir el GET.
            Timestamps.marcar(app, Timestamps.VEHICULOS);
        });
    }

    private void cacheOrdenes(List<OrdenEntity> data) {
        ioExecutor.execute(() -> {
            if (data != null) {
                // Pull = reemplazo: las ordenes borradas en el servidor salen de Room.
                db.runInTransaction(() -> {
                    db.ordenDao().deleteAll();
                    db.ordenDao().insertAll(data);
                });
                Timestamps.marcar(app, Timestamps.ORDENES);
            }
        });
    }

    private void cacheCitas(List<CitaEntity> data) {
        ioExecutor.execute(() -> {
            if (data != null) {
                db.citaDao().insertAll(data);
                Timestamps.marcar(app, Timestamps.CITAS);
            }
        });
    }

    private void cacheTalleres(List<TallerEntity> data) {
        ioExecutor.execute(() -> {
            if (data != null) {
                // Pull = reemplazo: los talleres borrados en el servidor salen de Room.
                db.runInTransaction(() -> {
                    db.tallerDao().deleteAll();
                    db.tallerDao().insertAll(data);
                });
                Timestamps.marcar(app, Timestamps.TALLERES);
            }
        });
    }

    private void cacheServicios(List<ServicioEntity> data) {
        ioExecutor.execute(() -> {
            if (data != null) {
                // Pull = reemplazo: los servicios borrados en el servidor salen de Room.
                db.runInTransaction(() -> {
                    db.servicioDao().deleteAll();
                    db.servicioDao().insertAll(data);
                });
                Timestamps.marcar(app, Timestamps.SERVICIOS);
            }
        });
    }

    private static class PendingChange {
        final String entityType;
        final String entityId;

        PendingChange(String entityType, String entityId) {
            this.entityType = entityType;
            this.entityId = entityId;
        }
    }

    /** Resultado de subir un cambio pendiente: la fila ya sincronizada o el mensaje de error. */
    public static class ResultadoPush {
        public final VehiculoEntity entidad;
        public final String error;

        private ResultadoPush(VehiculoEntity entidad, String error) {
            this.entidad = entidad;
            this.error = error;
        }

        static ResultadoPush ok(VehiculoEntity entidad) {
            return new ResultadoPush(entidad, null);
        }

        static ResultadoPush error(String error) {
            return new ResultadoPush(null, error);
        }

        public boolean isOk() {
            return error == null;
        }
    }
}
