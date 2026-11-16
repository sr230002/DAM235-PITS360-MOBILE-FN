package com.dramos.pits360.data.sync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;

import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Tecnico;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.Request;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

/**
 * GET /usuarios (tecnicos) es solo de ADMIN: un cliente que entre al sync no debe
 * llamarlo ni acabar en ERROR por el 403.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class SyncRepositoryTest {

    private AppDatabase db;
    private TokenStore tokenStore;
    private CatalogoFalso catalogo;
    private final List<String> llamadas = new ArrayList<>();

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        tokenStore = new TokenStore(context);
        tokenStore.saveToken("jwt-de-prueba");
        catalogo = new CatalogoFalso();
        SyncStatus.getInstance().setState(SyncStatus.State.SYNCED);
        // Sin taller el paso de catalogo no se ejecuta y el test no probaria nada.
        db.tallerDao().insert(taller("t1"));
    }

    @After
    public void tearDown() {
        db.close();
        tokenStore.clear();
    }

    @Test
    public void cliente_noPideUsuariosYTerminaSincronizado() {
        tokenStore.saveProfile("u1", "Cliente", "cliente@pits360.com", "cliente");
        SyncRepository sync = new SyncRepository(api(), db, tokenStore, catalogo,
                new WorkflowFalso(), true);

        sync.syncAll();

        assertTrue("El sync no termino", esperarFin());
        assertEquals(SyncStatus.State.SYNCED, sync.getSyncStatus().getCurrent());
        assertFalse("El cliente llamo a GET /usuarios", llamadas.contains("getTecnicos"));
        assertEquals(0, catalogo.tecnicosPedidos);
        assertEquals("El catalogo admin no es del cliente", 0, catalogo.horariosPedidos);
    }

    @Test
    public void admin_siPideLosTecnicosDeCadaTaller() {
        tokenStore.saveProfile("a1", "Admin", "admin@pits360.com", "admin");
        SyncRepository sync = new SyncRepository(api(), db, tokenStore, catalogo,
                new WorkflowFalso(), true);

        sync.syncAll();

        assertTrue("El sync no termino", esperarFin());
        assertEquals(SyncStatus.State.SYNCED, sync.getSyncStatus().getCurrent());
        assertEquals(1, catalogo.tecnicosPedidos);
    }

    @Test
    public void pull_reemplazaTalleresYQuitaLosBorradosEnElServidor() {
        tokenStore.saveProfile("a1", "Admin", "admin@pits360.com", "admin");
        db.tallerDao().insert(taller("fantasma"));
        SyncRepository sync = new SyncRepository(api(), db, tokenStore, catalogo,
                new WorkflowFalso(), true);

        sync.syncAll();

        assertTrue("El sync no termino", esperarFin());
        // cacheTalleres corre en el ioExecutor antes de SYNCED.
        assertEquals(1, db.tallerDao().getAll().size());
        assertEquals("t1", db.tallerDao().getAll().get(0).id);
    }

    @Test
    public void pull_reemplazaOrdenesYQuitaLasBorradasEnElServidor() {
        tokenStore.saveProfile("a1", "Admin", "admin@pits360.com", "admin");
        OrdenEntity fantasma = new OrdenEntity();
        fantasma.id = "fantasma";
        db.ordenDao().insert(fantasma);
        SyncRepository sync = new SyncRepository(api(), db, tokenStore, catalogo,
                new WorkflowFalso(), true);

        sync.syncAll();

        assertTrue("El sync no termino", esperarFin());
        assertTrue(db.ordenDao().getAll().isEmpty());
    }

    private static boolean esperarFin() {
        long limite = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < limite) {
            SyncStatus.State estado = SyncStatus.getInstance().getCurrent();
            if (estado == SyncStatus.State.SYNCED || estado == SyncStatus.State.ERROR) {
                return true;
            }
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    /** Pull vacio: cada lista responde OK para que la cadena llegue al final. */
    private Pits360Api api() {
        return (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class[]{Pits360Api.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        switch (method.getName()) {
                            case "equals": return proxy == args[0];
                            case "hashCode": return System.identityHashCode(proxy);
                            default: return "Pits360ApiFalsa";
                        }
                    }
                    llamadas.add(method.getName());
                    ApiResponse<Object> envelope = new ApiResponse<>();
                    // El pull de talleres trae t1: el reemplazo no debe vaciar la cache.
                    envelope.data = "getTalleres".equals(method.getName())
                            ? new ArrayList<>(Collections.singletonList(taller("t1")))
                            : new ArrayList<>();
                    return new Llamada<>(Response.success(envelope));
                });
    }

    private static TallerEntity taller(String id) {
        return new TallerEntity(id, "Taller " + id, "Calle 1", "555-0100", 4.5, 0.0, 0.0);
    }

    /** Solo interesa contar cuantas veces se piden tecnicos. */
    private static class CatalogoFalso implements AdminCatalogoRepository {

        int tecnicosPedidos;
        int horariosPedidos;

        @Override
        public void listarTecnicos(String tallerId, Callback<List<TecnicoEntity>> callback) {
            tecnicosPedidos++;
            callback.onSuccess(new ArrayList<>());
        }

        @Override
        public void listarHorarios(String tallerId, Callback<List<HorarioDto>> callback) {
            horariosPedidos++;
            callback.onSuccess(new ArrayList<>());
        }

        @Override
        public void crearTaller(TallerEntity taller, Callback<TallerEntity> callback) { }

        @Override
        public void actualizarTaller(String id, TallerEntity taller,
                                     Callback<TallerEntity> callback) { }

        @Override
        public void subirFotoTaller(String id, File foto, Callback<TallerEntity> callback) { }

        @Override
        public void crearServicio(ServicioEntity servicio, Callback<ServicioEntity> callback) { }

        @Override
        public void actualizarServicio(String id, ServicioEntity servicio,
                                       Callback<ServicioEntity> callback) { }

        @Override
        public void subirFotoServicio(String id, File foto, Callback<ServicioEntity> callback) { }

        @Override
        public void crearTecnico(TecnicoRequestDto tecnico, Callback<TecnicoEntity> callback) { }

        @Override
        public void actualizarTecnico(String id, TecnicoRequestDto tecnico,
                                      Callback<TecnicoEntity> callback) { }

        @Override
        public void guardarHorarios(String tallerId, List<HorarioDto> horarios,
                                    Callback<List<HorarioDto>> callback) { }

        @Override
        public void disponibilidad(String tallerId, String fecha, String servicioId,
                                   Callback<List<SlotDto>> callback) { }
    }

    private static class WorkflowFalso implements OrdenWorkflowRepository {

        @Override
        public void eventos(String ordenId, Callback<List<OrdenEvento>> callback) {
            callback.onSuccess(Collections.emptyList());
        }

        @Override
        public void convertirCita(String citaId, String tecnicoId, Callback<Orden> callback) { }

        @Override
        public void asignarTecnico(String ordenId, String tecnicoId, Callback<Orden> callback) { }

        @Override
        public void avanzar(String ordenId, String estado, String nota,
                            Callback<Orden> callback) { }

        @Override
        public void nota(String ordenId, String texto, Callback<Orden> callback) { }

        @Override
        public void pagar(String ordenId, String metodo, double monto, String referencia,
                          Callback<Orden> callback) { }

        @Override
        public void cerrar(String ordenId, Callback<Orden> callback) { }

        @Override
        public void cancelar(String ordenId, String nota, Callback<Orden> callback) { }

        @Override
        public void tecnicos(String tallerId, Callback<List<Tecnico>> callback) { }
    }

    /** Call sincrona: el sync avanza sin red real. */
    private static class Llamada<T> implements Call<T> {

        private final Response<T> response;

        Llamada(Response<T> response) {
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
            return new Llamada<>(response);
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
