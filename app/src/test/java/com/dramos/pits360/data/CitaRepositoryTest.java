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
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.util.concurrent.Executor;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class CitaRepositoryTest {

    private AppDatabase db;
    private Captura captura;
    private CitaRepository repo;

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        captura = new Captura();
        Executor directo = Runnable::run;
        repo = new CitaRepositoryImpl(api(captura), db, new TokenStore(context), directo);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void crear_enviaSoloLosCamposDeLaReservaYGuardaEnRoom() {
        captura.llamada = llamada(Response.success(envelope(entidad("c1"))));

        repo.crear(cita(), new Callback<Cita>() {
            @Override
            public void onSuccess(Cita result) {
                assertEquals("c1", result.id);
            }

            @Override
            public void onError(String message) {
                throw new AssertionError(message);
            }
        });
        idleMain();

        CitaEntity enviada = captura.enviada;
        assertNotNull(enviada);
        assertEquals("2026-11-05", enviada.fecha);
        assertEquals("09:00", enviada.hora);
        assertEquals("v1", enviada.vehiculoId);
        assertEquals("t1", enviada.tallerId);
        assertEquals("s1", enviada.servicioId);
        // El servidor pone dueño y estado: no deben viajar desde la app.
        assertNull(enviada.estado);
        assertNull(enviada.usuarioId);
        assertEquals(1, db.citaDao().getAll().size());
    }

    @Test
    public void crear_conflicto409_devuelveSlotOcupadoSinGuardar() {
        ResponseBody body = ResponseBody.create("{}", MediaType.parse("application/json"));
        captura.llamada = llamada(Response.error(409, body));
        final String[] mensaje = new String[1];

        repo.crear(cita(), new Callback<Cita>() {
            @Override
            public void onSuccess(Cita result) {
                throw new AssertionError("No deberia crear la cita");
            }

            @Override
            public void onError(String error) {
                mensaje[0] = error;
            }
        });
        idleMain();

        assertEquals(CitaRepository.SLOT_OCUPADO, mensaje[0]);
        assertTrue(db.citaDao().getAll().isEmpty());
    }

    // Helpers ---------------------------------------------------------------

    private static Cita cita() {
        Cita cita = new Cita();
        cita.fecha = "2026-11-05";
        cita.hora = "09:00";
        cita.servicioId = "s1";
        cita.vehiculo = new Vehiculo("v1", "ABC-123", "Toyota", "Hilux", 2022, 1000);
        Taller taller = new Taller();
        taller.id = "t1";
        cita.taller = taller;
        return cita;
    }

    private static CitaEntity entidad(String id) {
        CitaEntity entity = new CitaEntity();
        entity.id = id;
        entity.fecha = "2026-11-05";
        entity.hora = "09:00";
        entity.estado = "PROGRAMADA";
        entity.vehiculoId = "v1";
        entity.tallerId = "t1";
        entity.servicioId = "s1";
        return entity;
    }

    private static ApiResponse<CitaEntity> envelope(CitaEntity data) {
        ApiResponse<CitaEntity> envelope = new ApiResponse<>();
        envelope.data = data;
        envelope.message = "ok";
        return envelope;
    }

    private static void idleMain() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static Pits360Api api(Captura captura) {
        return (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class[]{Pits360Api.class},
                (proxy, method, args) -> {
                    if ("crearCita".equals(method.getName())) {
                        captura.enviada = (CitaEntity) args[0];
                        return captura.llamada;
                    }
                    return null;
                });
    }

    private static Call<ApiResponse<CitaEntity>> llamada(Response<ApiResponse<CitaEntity>> response) {
        return new Llamada<>(response);
    }

    private static class Captura {
        Call<ApiResponse<CitaEntity>> llamada;
        CitaEntity enviada;
    }

    /** Call sincrona: el test no necesita MockWebServer. */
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
        public okhttp3.Request request() {
            return null;
        }

        @Override
        public Timeout timeout() {
            return null;
        }
    }
}
