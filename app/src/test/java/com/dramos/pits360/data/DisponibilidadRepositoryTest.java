package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.model.Slot;

import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Response;

public class DisponibilidadRepositoryTest {

    @Test
    public void disponibilidad_mapeaSlotsDelServidor() {
        Response<ApiResponse<List<SlotDto>>> respuesta = Response.success(
                envelope(Arrays.asList(slot("09:00", true), slot("10:00", false))));
        DisponibilidadRepository repo = new DisponibilidadRepositoryImpl(api(llamada(respuesta)));

        final List<Slot> recibidos = new ArrayList<>();
        repo.disponibilidad("t1", "2026-11-05", "s1", new Callback<List<Slot>>() {
            @Override
            public void onSuccess(List<Slot> result) {
                recibidos.addAll(result);
            }

            @Override
            public void onError(String message) {
                throw new AssertionError(message);
            }
        });

        assertEquals(2, recibidos.size());
        assertEquals("09:00", recibidos.get(0).hora);
        assertTrue(recibidos.get(0).disponible);
        assertFalse(recibidos.get(1).disponible);
    }

    @Test
    public void disponibilidad_errorHttp_devuelveErrorSinDatos() {
        Response<ApiResponse<List<SlotDto>>> error = Response.error(500,
                ResponseBody.create("{}", MediaType.parse("application/json")));
        DisponibilidadRepository repo = new DisponibilidadRepositoryImpl(api(llamada(error)));

        final String[] mensaje = new String[1];
        repo.disponibilidad("t1", "2026-11-05", "s1", new Callback<List<Slot>>() {
            @Override
            public void onSuccess(List<Slot> result) {
                throw new AssertionError("No deberia devolver slots");
            }

            @Override
            public void onError(String error) {
                mensaje[0] = error;
            }
        });

        assertNotNull(mensaje[0]);
        assertTrue(mensaje[0].contains("500"));
    }

    @Test
    public void disponibilidad_sinRed_devuelveSinConexion() {
        Call<ApiResponse<List<SlotDto>>> fallo = new Llamada<>(null,
                new IOException("offline"));
        DisponibilidadRepository repo = new DisponibilidadRepositoryImpl(api(fallo));

        final String[] mensaje = new String[1];
        repo.disponibilidad("t1", "2026-11-05", "s1", new Callback<List<Slot>>() {
            @Override
            public void onSuccess(List<Slot> result) {
                throw new AssertionError("No deberia devolver slots");
            }

            @Override
            public void onError(String error) {
                mensaje[0] = error;
            }
        });

        assertEquals(DisponibilidadRepositoryImpl.SIN_CONEXION, mensaje[0]);
    }

    // Helpers ---------------------------------------------------------------

    private static Pits360Api api(Call<ApiResponse<List<SlotDto>>> disponibilidad) {
        return (Pits360Api) Proxy.newProxyInstance(
                Pits360Api.class.getClassLoader(),
                new Class[]{Pits360Api.class},
                (proxy, method, args) ->
                        "getDisponibilidad".equals(method.getName()) ? disponibilidad : null);
    }

    private static Call<ApiResponse<List<SlotDto>>> llamada(
            Response<ApiResponse<List<SlotDto>>> respuesta) {
        return new Llamada<>(respuesta, null);
    }

    private static ApiResponse<List<SlotDto>> envelope(List<SlotDto> slots) {
        ApiResponse<List<SlotDto>> envelope = new ApiResponse<>();
        envelope.data = slots;
        envelope.message = "ok";
        return envelope;
    }

    private static SlotDto slot(String hora, boolean disponible) {
        SlotDto dto = new SlotDto();
        dto.hora = hora;
        dto.disponible = disponible;
        return dto;
    }

    /** Call sincrona: el test no necesita MockWebServer. */
    private static class Llamada<T> implements Call<T> {

        private final Response<T> response;
        private final Throwable error;

        Llamada(Response<T> response, Throwable error) {
            this.response = response;
            this.error = error;
        }

        @Override
        public Response<T> execute() {
            return response;
        }

        @Override
        public void enqueue(retrofit2.Callback<T> callback) {
            if (error != null) {
                callback.onFailure(this, error);
            } else {
                callback.onResponse(this, response);
            }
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
            return new Llamada<>(response, error);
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
