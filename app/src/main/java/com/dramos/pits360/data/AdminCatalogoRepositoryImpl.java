package com.dramos.pits360.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.HorarioEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Catalogo admin: escribe en la API y, solo si la respuesta es correcta,
 * refresca Room. Un error HTTP no toca la cache local.
 *
 * shortcut: no borra tecnicos eliminados en el servidor; TecnicoDao no tiene
 * deleteByTaller. Añadir cuando se migre el DAO.
 */
public class AdminCatalogoRepositoryImpl implements AdminCatalogoRepository {

    private final Pits360Api api;
    private final AppDatabase db;
    private final Executor ioExecutor;

    public AdminCatalogoRepositoryImpl(Context context) {
        this(RetrofitClient.getInstance(context.getApplicationContext()).getApi(),
                AppDatabase.getInstance(context.getApplicationContext()),
                Executors.newSingleThreadExecutor());
    }

    /** Inyectable para tests: API falsa, Room in-memory y executor directo. */
    AdminCatalogoRepositoryImpl(Pits360Api api, AppDatabase db, Executor ioExecutor) {
        this.api = api;
        this.db = db;
        this.ioExecutor = ioExecutor;
    }

    @Override
    public void crearTaller(TallerEntity taller, Callback<TallerEntity> callback) {
        enviar(api.crearTaller(taller), datos -> db.tallerDao().insert(datos), callback);
    }

    @Override
    public void actualizarTaller(String id, TallerEntity taller, Callback<TallerEntity> callback) {
        enviar(api.actualizarTaller(id, taller), datos -> db.tallerDao().insert(datos), callback);
    }

    @Override
    public void subirFotoTaller(String id, File foto, Callback<TallerEntity> callback) {
        enviar(api.subirFotoTaller(id, archivo(foto)),
                datos -> db.tallerDao().insert(datos), callback);
    }

    @Override
    public void crearServicio(ServicioEntity servicio, Callback<ServicioEntity> callback) {
        enviar(api.crearServicio(servicio), datos -> db.servicioDao().insert(datos), callback);
    }

    @Override
    public void actualizarServicio(String id, ServicioEntity servicio,
                                   Callback<ServicioEntity> callback) {
        enviar(api.actualizarServicio(id, servicio),
                datos -> db.servicioDao().insert(datos), callback);
    }

    @Override
    public void subirFotoServicio(String id, File foto, Callback<ServicioEntity> callback) {
        enviar(api.subirFotoServicio(id, archivo(foto)),
                datos -> db.servicioDao().insert(datos), callback);
    }

    @Override
    public void crearTecnico(TecnicoRequestDto tecnico, Callback<TecnicoEntity> callback) {
        enviar(api.crearTecnico(tecnico), datos -> guardarTecnico(datos), callback);
    }

    @Override
    public void actualizarTecnico(String id, TecnicoRequestDto tecnico,
                                  Callback<TecnicoEntity> callback) {
        enviar(api.actualizarTecnico(id, tecnico), datos -> guardarTecnico(datos), callback);
    }

    @Override
    public void listarTecnicos(String tallerId, Callback<List<TecnicoEntity>> callback) {
        enviar(api.getTecnicos("tecnico", tallerId),
                datos -> db.tecnicoDao().insertAll(datos), callback);
    }

    @Override
    public void listarHorarios(String tallerId, Callback<List<HorarioDto>> callback) {
        enviar(api.getHorarios(tallerId),
                datos -> db.runInTransaction(() -> {
                    // Reemplazo por taller: un dia borrado en el servidor no debe quedar en Room.
                    db.horarioDao().deleteByTaller(tallerId);
                    db.horarioDao().insertAll(aEntidades(datos, tallerId));
                }), callback);
    }

    @Override
    public void guardarHorarios(String tallerId, List<HorarioDto> horarios,
                                Callback<List<HorarioDto>> callback) {
        List<HorarioDto> payload = new ArrayList<>(horarios.size());
        for (HorarioDto h : horarios) {
            HorarioDto dto = new HorarioDto();
            dto.diaSemana = h.diaSemana;
            dto.horaInicio = h.horaInicio;
            dto.horaFin = h.horaFin;
            dto.activo = h.activo;
            payload.add(dto);
        }
        enviar(api.guardarHorarios(tallerId, payload),
                datos -> db.horarioDao().insertAll(aEntidades(datos, tallerId)), callback);
    }

    @Override
    public void disponibilidad(String tallerId, String fecha, String servicioId,
                               Callback<List<SlotDto>> callback) {
        enviar(api.getDisponibilidad(tallerId, fecha, servicioId), null, callback);
    }

    // Helpers ---------------------------------------------------------------

    private interface Escritura<T> {
        void guardar(T datos);
    }

    /** Ejecuta la llamada; en exito escribe Room (si hay escritura) y avisa en el hilo principal. */
    private <T> void enviar(Call<ApiResponse<T>> call, Escritura<T> escritura,
                            Callback<T> callback) {
        call.enqueue(new retrofit2.Callback<ApiResponse<T>>() {
            @Override
            public void onResponse(Call<ApiResponse<T>> call,
                                   Response<ApiResponse<T>> response) {
                ApiResponse<T> envelope = response.body();
                if (!response.isSuccessful() || envelope == null || envelope.data == null) {
                    callback.onError(mensaje(envelope, response.code()));
                    return;
                }
                T datos = envelope.data;
                if (escritura == null) {
                    callback.onSuccess(datos);
                    return;
                }
                ioExecutor.execute(() -> {
                    try {
                        escritura.guardar(datos);
                    } catch (Exception e) {
                        main(() -> callback.onError("Error de cache local: " + e.getMessage()));
                        return;
                    }
                    main(() -> callback.onSuccess(datos));
                });
            }

            @Override
            public void onFailure(Call<ApiResponse<T>> call, Throwable t) {
                callback.onError("Error de red: " + t.getMessage());
            }
        });
    }

    private void guardarTecnico(TecnicoEntity tecnico) {
        db.tecnicoDao().insertAll(Collections.singletonList(tecnico));
    }

    private static List<HorarioEntity> aEntidades(List<HorarioDto> datos, String tallerId) {
        List<HorarioEntity> result = new ArrayList<>(datos.size());
        for (HorarioDto d : datos) {
            result.add(new HorarioEntity(d.id, d.tallerId != null ? d.tallerId : tallerId,
                    d.diaSemana, d.horaInicio, d.horaFin, d.activo));
        }
        return result;
    }

    /** La API solo acepta image/jpeg, png o webp: se manda el mime real del JPEG generado. */
    private static MultipartBody.Part archivo(File foto) {
        RequestBody body = RequestBody.create(foto, MediaType.parse("image/jpeg"));
        return MultipartBody.Part.createFormData("file", foto.getName(), body);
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
