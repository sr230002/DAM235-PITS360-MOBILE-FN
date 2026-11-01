package com.dramos.pits360.data;

import android.content.Context;

import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Carga talleres/servicios/vehiculos en Room antes de pintar un detalle.
 * Los repositorios ya intentan API primero y escriben cache al responder;
 * aqui solo se combinan las tres listas para resolver ids.
 */
public final class CatalogoPrecarga {

    public interface OnCatalogoListo {
        void onListo(List<Taller> talleres, List<Servicio> servicios, List<Vehiculo> vehiculos);
    }

    private CatalogoPrecarga() {}

    public static void cargar(Context context, OnCatalogoListo callback) {
        Context app = context.getApplicationContext();
        final List<Taller> talleres = new ArrayList<>();
        final List<Servicio> servicios = new ArrayList<>();
        final List<Vehiculo> vehiculos = new ArrayList<>();
        final AtomicInteger pendientes = new AtomicInteger(3);

        new TallerRepositoryImpl(app).getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                talleres.addAll(result);
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }

            @Override
            public void onError(String message) {
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }
        });
        new ServicioRepositoryImpl(app).getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                servicios.addAll(result);
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }

            @Override
            public void onError(String message) {
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }
        });
        new VehiculoRepositoryImpl(app).getVehiculos(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> result) {
                vehiculos.addAll(result);
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }

            @Override
            public void onError(String message) {
                listo(pendientes, callback, talleres, servicios, vehiculos);
            }
        });
    }

    private static void listo(AtomicInteger pendientes, OnCatalogoListo callback,
                              List<Taller> talleres, List<Servicio> servicios,
                              List<Vehiculo> vehiculos) {
        if (pendientes.decrementAndGet() == 0) {
            callback.onListo(talleres, servicios, vehiculos);
        }
    }
}
