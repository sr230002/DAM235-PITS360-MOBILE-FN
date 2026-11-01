package com.dramos.pits360.data;

import android.content.Context;

import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.model.Slot;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Response;

public class DisponibilidadRepositoryImpl implements DisponibilidadRepository {

    public static final String SIN_CONEXION = "Sin conexión";

    private final Pits360Api api;

    public DisponibilidadRepositoryImpl(Context context) {
        this(RetrofitClient.getInstance(context.getApplicationContext()).getApi());
    }

    /** Inyectable para tests. */
    DisponibilidadRepositoryImpl(Pits360Api api) {
        this.api = api;
    }

    @Override
    public void disponibilidad(String tallerId, String fecha, String servicioId,
                               Callback<List<Slot>> callback) {
        api.getDisponibilidad(tallerId, fecha, servicioId)
                .enqueue(new retrofit2.Callback<ApiResponse<List<SlotDto>>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<List<SlotDto>>> call,
                                           Response<ApiResponse<List<SlotDto>>> response) {
                        ApiResponse<List<SlotDto>> envelope = response.body();
                        if (!response.isSuccessful() || envelope == null || envelope.data == null) {
                            callback.onError(mensaje(envelope, response.code()));
                            return;
                        }
                        callback.onSuccess(map(envelope.data));
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<List<SlotDto>>> call, Throwable t) {
                        callback.onError(SIN_CONEXION);
                    }
                });
    }

    private static List<Slot> map(List<SlotDto> dtos) {
        List<Slot> slots = new ArrayList<>(dtos.size());
        for (SlotDto dto : dtos) {
            slots.add(new Slot(dto.hora, dto.disponible));
        }
        return slots;
    }

    private static String mensaje(ApiResponse<?> envelope, int code) {
        if (envelope != null && envelope.message != null && !envelope.message.isEmpty()) {
            return envelope.message;
        }
        return "Error del servidor: " + code;
    }
}
