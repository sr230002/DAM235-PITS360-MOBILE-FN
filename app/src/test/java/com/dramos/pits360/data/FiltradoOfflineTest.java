package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;

import androidx.room.Room;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.Vehiculo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.Executor;

import okhttp3.Request;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Sin red, Room no puede devolver filas de otro usuario: la cache se filtra por
 * dueño (ordenes usuarioId/tecnicoId, vehiculos usuarioId) y sin sesion va vacia.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class FiltradoOfflineTest {

    private AppDatabase db;
    private TokenStore tokenStore;
    private final Executor directo = Runnable::run;

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        tokenStore = new TokenStore(context);
        tokenStore.clear();
    }

    @After
    public void tearDown() {
        db.close();
        tokenStore.clear();
    }

    @Test
    public void ordenesOffline_cliente_soloVeLasSuyas() {
        sesion("u1", "cliente");
        db.ordenDao().insert(orden("o1", "u1", null, null));
        db.ordenDao().insert(orden("o2", "u2", null, null));
        db.ordenDao().insert(orden("o3", "u3", "u1", null));

        ResultadoOrden resultado = ordenesOffline();

        assertNull(resultado.error);
        assertEquals(1, resultado.ordenes.size());
        assertEquals("o1", resultado.ordenes.get(0).id);
    }

    @Test
    public void ordenesOffline_tecnico_soloVeLasAsignadas() {
        sesion("t1", "tecnico");
        db.ordenDao().insert(orden("o1", "u1", null, null));
        db.ordenDao().insert(orden("o2", "u2", "t1", null));

        ResultadoOrden resultado = ordenesOffline();

        assertNull(resultado.error);
        assertEquals(1, resultado.ordenes.size());
        assertEquals("o2", resultado.ordenes.get(0).id);
    }

    @Test
    public void ordenesOffline_sinSesion_noSirveCache() {
        db.ordenDao().insert(orden("o1", "u1", null, null));

        ResultadoOrden resultado = ordenesOffline();

        assertNotNull("Sin sesion no debe servir la cache", resultado.error);
        assertTrue(resultado.ordenes.isEmpty());
    }

    @Test
    public void ordenesOffline_adminScoped_soloVeLasDeSuTaller() {
        sesion("a1", "admin", "aaa1");
        db.ordenDao().insert(orden("o1", "u1", null, "aaa1"));
        db.ordenDao().insert(orden("o2", "u2", null, "aaa2"));

        ResultadoOrden resultado = ordenesOffline();

        assertNull(resultado.error);
        assertEquals(1, resultado.ordenes.size());
        assertEquals("o1", resultado.ordenes.get(0).id);
    }

    @Test
    public void ordenesOffline_adminGlobal_veTodas() {
        sesion("a1", "admin");
        db.ordenDao().insert(orden("o1", "u1", null, "aaa1"));
        db.ordenDao().insert(orden("o2", "u2", null, "aaa2"));

        ResultadoOrden resultado = ordenesOffline();

        assertNull(resultado.error);
        assertEquals(2, resultado.ordenes.size());
    }

    @Test
    public void ordenesRed_adminScoped_reemplazaCacheYFiltraPorTaller() {
        sesion("a1", "admin", "aaa1");
        db.ordenDao().insert(orden("fantasma", "u1", null, "aaa1"));
        List<OrdenEntity> servidor = new java.util.ArrayList<>();
        servidor.add(orden("o1", "u2", null, "aaa1"));
        servidor.add(orden("o2", "u3", null, "aaa2"));

        OrdenRepositoryImpl repo = new OrdenRepositoryImpl(apiConOrdenes(servidor), db,
                tokenStore, directo);
        final ResultadoOrden resultado = new ResultadoOrden();
        repo.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                resultado.ordenes = result;
            }

            @Override
            public void onError(String message) {
                resultado.error = message;
            }
        });
        Shadows.shadowOf(Looper.getMainLooper()).idle();

        assertNull(resultado.error);
        assertEquals(1, resultado.ordenes.size());
        assertEquals("o1", resultado.ordenes.get(0).id);
        assertNull("El pull reemplaza la cache", db.ordenDao().getById("fantasma"));
    }

    @Test
    public void vehiculosOffline_cliente_soloVeLosSuyos() {
        sesion("u1", "cliente");
        db.vehiculoDao().insert(vehiculo("v1", "u1"));
        db.vehiculoDao().insert(vehiculo("v2", "u2"));

        ResultadoVehiculo resultado = vehiculosOffline();

        assertNull(resultado.error);
        assertEquals(1, resultado.vehiculos.size());
        assertEquals("v1", resultado.vehiculos.get(0).id);
    }

    @Test
    public void vehiculosOffline_admin_veTodos() {
        sesion("a1", "admin");
        db.vehiculoDao().insert(vehiculo("v1", "u1"));
        db.vehiculoDao().insert(vehiculo("v2", "u2"));

        ResultadoVehiculo resultado = vehiculosOffline();

        assertNull(resultado.error);
        assertEquals(2, resultado.vehiculos.size());
    }

    // Helpers ---------------------------------------------------------------

    private void sesion(String id, String rol) {
        sesion(id, rol, null);
    }

    private void sesion(String id, String rol, String tallerId) {
        tokenStore.saveToken("jwt-de-prueba");
        tokenStore.saveProfile(id, "Usuario " + id, id + "@pits360.com", rol,
                null, null, null, tallerId);
    }

    private ResultadoOrden ordenesOffline() {
        OrdenRepositoryImpl repo = new OrdenRepositoryImpl(apiSinRed(), db, tokenStore, directo);
        final ResultadoOrden resultado = new ResultadoOrden();
        repo.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                resultado.ordenes = result;
            }

            @Override
            public void onError(String message) {
                resultado.error = message;
            }
        });
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return resultado;
    }

    private ResultadoVehiculo vehiculosOffline() {
        // El pull offline no toca el sync: basta el singleton real del contexto.
        VehiculoRepositoryImpl repo = new VehiculoRepositoryImpl(apiSinRed(), db,
                SyncRepository.getInstance(RuntimeEnvironment.getApplication()),
                tokenStore, directo);
        final ResultadoVehiculo resultado = new ResultadoVehiculo();
        repo.getVehiculos(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> result) {
                resultado.vehiculos = result;
            }

            @Override
            public void onError(String message) {
                resultado.error = message;
            }
        });
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return resultado;
    }

    private static OrdenEntity orden(String id, String usuarioId, String tecnicoId,
                                     String tallerId) {
        OrdenEntity orden = new OrdenEntity();
        orden.id = id;
        orden.numero = "ORD-" + id;
        orden.estado = "RECIBIDA";
        orden.usuarioId = usuarioId;
        orden.tecnicoId = tecnicoId;
        orden.tallerId = tallerId;
        return orden;
    }

    private static VehiculoEntity vehiculo(String id, String usuarioId) {
        VehiculoEntity vehiculo = new VehiculoEntity();
        vehiculo.id = id;
        vehiculo.placa = "ABC" + id;
        vehiculo.marca = "Toyota";
        vehiculo.modelo = "Corolla";
        vehiculo.anio = 2020;
        vehiculo.kilometraje = 1000;
        vehiculo.estadoSincronizacion = VehiculoEntity.SYNCED;
        vehiculo.usuarioId = usuarioId;
        return vehiculo;
    }

    /** Toda llamada falla: fuerza la rama de cache. */
    private static Pits360Api apiSinRed() {
        return (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class[]{Pits360Api.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return method.getName().equals("hashCode")
                                ? System.identityHashCode(proxy) : "Pits360ApiSinRed";
                    }
                    return new LlamadaFallida<>();
                });
    }

    /** GET /ordenes responde la lista dada; el resto de llamadas falla. */
    private static Pits360Api apiConOrdenes(List<OrdenEntity> ordenes) {
        return (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class[]{Pits360Api.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return method.getName().equals("hashCode")
                                ? System.identityHashCode(proxy) : "Pits360ApiConOrdenes";
                    }
                    ApiResponse<List<OrdenEntity>> envelope = new ApiResponse<>();
                    envelope.data = ordenes;
                    return new LlamadaOk<>(Response.success(envelope));
                });
    }

    private static class ResultadoOrden {
        List<Orden> ordenes = new java.util.ArrayList<>();
        String error;
    }

    private static class ResultadoVehiculo {
        List<Vehiculo> vehiculos = new java.util.ArrayList<>();
        String error;
    }

    /** Call sincrona con respuesta OK. */
    private static class LlamadaOk<T> implements Call<T> {

        private final Response<T> response;

        LlamadaOk(Response<T> response) {
            this.response = response;
        }

        @Override
        public Response<T> execute() {
            return response;
        }

        @Override
        public void enqueue(retrofit2.Callback<T> callback) {
            callback.onResponse(this, response);
        }

        @Override
        public boolean isExecuted() {
            return true;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new LlamadaOk<>(response);
        }

        @Override
        public Request request() {
            return null;
        }

        @Override
        public Timeout timeout() {
            return null;
        }
    }

    private static class LlamadaFallida<T> implements Call<T> {
        @Override
        public Response<T> execute() {
            return null;
        }

        @Override
        public void enqueue(retrofit2.Callback<T> callback) {
            callback.onFailure(this, new IOException("sin red"));
        }

        @Override
        public boolean isExecuted() {
            return true;
        }

        @Override
        public void cancel() {
        }

        @Override
        public boolean isCanceled() {
            return false;
        }

        @Override
        public Call<T> clone() {
            return new LlamadaFallida<>();
        }

        @Override
        public Request request() {
            return null;
        }

        @Override
        public Timeout timeout() {
            return null;
        }
    }
}
