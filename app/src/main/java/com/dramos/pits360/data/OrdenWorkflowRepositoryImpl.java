package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.AsignarTecnicoRequestDto;
import com.dramos.pits360.data.api.dto.AvanceRequestDto;
import com.dramos.pits360.data.api.dto.CancelarRequestDto;
import com.dramos.pits360.data.api.dto.NotaRequestDto;
import com.dramos.pits360.data.api.dto.OrdenEventoDto;
import com.dramos.pits360.data.api.dto.PagoRequestDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.OrdenEventoEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Tecnico;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Response;

public class OrdenWorkflowRepositoryImpl implements OrdenWorkflowRepository {

    private final Pits360Api api;
    private final AppDatabase db;
    private final Executor ioExecutor;

    public OrdenWorkflowRepositoryImpl(Context context) {
        this(RetrofitClient.getInstance(context.getApplicationContext()).getApi(),
                AppDatabase.getInstance(context.getApplicationContext()),
                Executors.newSingleThreadExecutor());
    }

    /** Inyectable para tests: API falsa, Room in-memory y executor directo. */
    OrdenWorkflowRepositoryImpl(Pits360Api api, AppDatabase db, Executor ioExecutor) {
        this.api = api;
        this.db = db;
        this.ioExecutor = ioExecutor;
    }

    @Override
    public void convertirCita(String citaId, String tecnicoId, Callback<Orden> callback) {
        enviar(api.convertirCita(citaId, new AsignarTecnicoRequestDto(tecnicoId)),
                this::guardarOrden, callback);
    }

    @Override
    public void asignarTecnico(String ordenId, String tecnicoId, Callback<Orden> callback) {
        enviar(api.asignarTecnico(ordenId, new AsignarTecnicoRequestDto(tecnicoId)),
                this::guardarOrden, callback);
    }

    @Override
    public void avanzar(String ordenId, String estado, String nota, Callback<Orden> callback) {
        enviar(api.avanzarOrden(ordenId, new AvanceRequestDto(estado, nota)),
                this::guardarOrden, callback);
    }

    @Override
    public void nota(String ordenId, String texto, Callback<Orden> callback) {
        enviar(api.agregarNota(ordenId, new NotaRequestDto(texto)),
                this::guardarOrden, callback);
    }

    @Override
    public void pagar(String ordenId, String metodo, double monto, String referencia,
                      Callback<Orden> callback) {
        enviar(api.registrarPago(ordenId, new PagoRequestDto(metodo, monto, referencia)),
                this::guardarOrden, callback);
    }

    @Override
    public void cerrar(String ordenId, Callback<Orden> callback) {
        enviar(api.cerrarOrden(ordenId), this::guardarOrden, callback);
    }

    @Override
    public void cancelar(String ordenId, String nota, Callback<Orden> callback) {
        enviar(api.cancelarOrden(ordenId, new CancelarRequestDto(nota)),
                this::guardarOrden, callback);
    }

    @Override
    public void eventos(String ordenId, Callback<List<OrdenEvento>> callback) {
        enviar(api.getOrdenEventos(ordenId), this::guardarEventos, callback);
    }

    @Override
    public void tecnicos(String tallerId, Callback<List<Tecnico>> callback) {
        enviar(api.getTecnicos("tecnico", tallerId), this::aTecnicos, callback);
    }

    // Helpers ---------------------------------------------------------------

    private interface Transformacion<T, R> {
        R aplicar(T datos);
    }

    /** Ejecuta la llamada; en exito transforma (y escribe Room) fuera del hilo principal. */
    private <T, R> void enviar(Call<ApiResponse<T>> call, Transformacion<T, R> transformacion,
                               Callback<R> callback) {
        call.enqueue(new retrofit2.Callback<ApiResponse<T>>() {
            @Override
            public void onResponse(Call<ApiResponse<T>> call, Response<ApiResponse<T>> response) {
                ApiResponse<T> envelope = response.body();
                if (!response.isSuccessful() || envelope == null || envelope.data == null) {
                    callback.onError(mensaje(envelope, response.code()));
                    return;
                }
                T datos = envelope.data;
                ioExecutor.execute(() -> {
                    R resultado;
                    try {
                        resultado = transformacion.aplicar(datos);
                    } catch (Exception e) {
                        main(() -> callback.onError("Error de cache local: " + e.getMessage()));
                        return;
                    }
                    main(() -> callback.onSuccess(resultado));
                });
            }

            @Override
            public void onFailure(Call<ApiResponse<T>> call, Throwable t) {
                callback.onError("Error de red: " + t.getMessage());
            }
        });
    }

    private Orden guardarOrden(OrdenEntity entity) {
        db.ordenDao().insert(entity);
        return aModelo(entity);
    }

    private List<OrdenEvento> guardarEventos(List<OrdenEventoDto> dtos) {
        List<OrdenEventoEntity> entidades = new ArrayList<>(dtos.size());
        List<OrdenEvento> eventos = new ArrayList<>(dtos.size());
        for (OrdenEventoDto dto : dtos) {
            entidades.add(new OrdenEventoEntity(dto.id, dto.ordenId, dto.estado, dto.nota,
                    dto.usuarioId, dto.fecha));
            eventos.add(new OrdenEvento(dto.id, dto.ordenId, dto.estado, dto.nota,
                    dto.usuarioId, dto.fecha));
        }
        db.ordenEventoDao().insertAll(entidades);
        return eventos;
    }

    private List<Tecnico> aTecnicos(List<TecnicoEntity> entities) {
        List<Tecnico> tecnicos = new ArrayList<>(entities.size());
        for (TecnicoEntity e : entities) {
            tecnicos.add(new Tecnico(e.id, e.nombre, e.email, e.telefono, e.tallerId));
        }
        return tecnicos;
    }

    private static Orden aModelo(OrdenEntity e) {
        Orden orden = new Orden(e.id, e.numero, e.estado, null, null, e.fecha, e.total);
        orden.tecnicoId = e.tecnicoId;
        orden.tallerId = e.tallerId;
        orden.usuarioId = e.usuarioId;
        orden.vehiculoId = e.vehiculoId;
        orden.servicioId = e.servicioId;
        orden.citaId = e.citaId;
        orden.nota = e.nota;
        orden.trabajos = e.trabajos;
        orden.metodoPago = e.metodoPago;
        orden.avance = e.avance;
        return orden;
    }

    private static String mensaje(ApiResponse<?> envelope, int code) {
        if (envelope != null && envelope.message != null && !envelope.message.isEmpty()) {
            return envelope.message;
        }
        return "Error del servidor: " + code;
    }

    private static void main(Runnable r) {
        new Handler(Looper.getMainLooper()).post(r);
    }
}
