package com.dramos.pits360.data;

import com.dramos.pits360.model.Servicio;
import java.util.List;

public interface ServicioRepository {
    void getServicios(Callback<List<Servicio>> callback);

    /** Snapshot de Room sin red: pintado inmediato. Vacio = no hay cache. */
    void getServiciosDeCache(Callback<List<Servicio>> callback);

    /** Servicios activos del taller. La API no tiene endpoint por taller: filtra en cliente. */
    void serviciosPorTaller(String tallerId, Callback<List<Servicio>> callback);
}
