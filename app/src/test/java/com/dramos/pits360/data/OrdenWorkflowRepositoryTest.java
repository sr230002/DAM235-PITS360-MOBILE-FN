package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.os.Looper;

import androidx.room.Room;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.OrdenEventoDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.OrdenEventoEntity;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class OrdenWorkflowRepositoryTest {

    private AppDatabase db;
    private final Map<String, Call<?>> respuestas = new HashMap<>();
    private OrdenWorkflowRepository repo;

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        Pits360Api api = (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class<?>[]{Pits360Api.class},
                (proxy, method, args) -> respuestas.get(method.getName()));
        repo = new OrdenWorkflowRepositoryImpl(api, db, Runnable::run);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void pagar_exitoso_actualizaLaOrdenEnRoom() {
        respuestas.put("registrarPago", respuesta(orden("o1", "PAGADA")));
        final Orden[] recibida = new Orden[1];

        repo.pagar("o1", "EFECTIVO", 57.50, null, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                recibida[0] = result;
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
        idleMain();

        assertNotNull(recibida[0]);
        assertEquals("PAGADA", recibida[0].estado);
        assertEquals("PAGADA", db.ordenDao().getById("o1").estado);
    }

    @Test
    public void pagar_conError409_noTocaLaCache() {
        db.ordenDao().insert(orden("o1", "TERMINADA"));
        respuestas.put("registrarPago", errorHttp(409));
        final String[] error = new String[1];

        repo.pagar("o1", "EFECTIVO", 57.50, null, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                fail("No deberia pagar una orden no TERMINADA");
            }

            @Override
            public void onError(String message) {
                error[0] = message;
            }
        });
        idleMain();

        assertNotNull(error[0]);
        assertEquals("TERMINADA", db.ordenDao().getById("o1").estado);
    }

    @Test
    public void eventos_exitoso_guardaElTimeline() {
        respuestas.put("getOrdenEventos", respuesta(Arrays.asList(
                evento("e1", "RECIBIDA", "Ingreso"),
                evento("e2", "EN_PROCESO", null))));
        final List<OrdenEvento>[] recibidos = new List[1];

        repo.eventos("o1", new Callback<List<OrdenEvento>>() {
            @Override
            public void onSuccess(List<OrdenEvento> result) {
                recibidos[0] = result;
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
        idleMain();

        assertEquals(2, recibidos[0].size());
        List<OrdenEventoEntity> guardados = db.ordenEventoDao().getByOrden("o1");
        assertEquals(2, guardados.size());
        assertEquals("EN_PROCESO", guardados.get(1).estado);
    }

    @Test
    public void convertirCita_con403_noEscribeNada() {
        respuestas.put("convertirCita", errorHttp(403));
        final String[] error = new String[1];

        repo.convertirCita("c1", "t1", new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                fail("El cliente no puede convertir citas");
            }

            @Override
            public void onError(String message) {
                error[0] = message;
            }
        });
        idleMain();

        assertNotNull(error[0]);
        assertNull(db.ordenDao().getById("o1"));
        assertTrue(db.ordenDao().getAll().isEmpty());
    }

    // Helpers ---------------------------------------------------------------

    private static void idleMain() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static OrdenEntity orden(String id, String estado) {
        OrdenEntity entity = new OrdenEntity(id, "ORD-2026-0001", estado, "v1", "t1",
                "2026-11-02", 57.50);
        return entity;
    }

    private static OrdenEventoDto evento(String id, String estado, String nota) {
        OrdenEventoDto dto = new OrdenEventoDto();
        dto.id = id;
        dto.ordenId = "o1";
        dto.estado = estado;
        dto.nota = nota;
        dto.fecha = "2026-11-02T10:30:00";
        return dto;
    }

    private static <T> Call<ApiResponse<T>> respuesta(T data) {
        ApiResponse<T> envelope = new ApiResponse<>();
        envelope.data = data;
        envelope.message = "ok";
        return new Llamada<>(Response.success(envelope));
    }

    private static <T> Call<ApiResponse<T>> errorHttp(int code) {
        ResponseBody body = ResponseBody.create("{}", MediaType.parse("application/json"));
        return new Llamada<>(Response.error(code, body));
    }

    /** Call sincrona: los tests no necesitan MockWebServer. */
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
