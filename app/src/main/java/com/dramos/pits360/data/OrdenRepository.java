package com.dramos.pits360.data;

import com.dramos.pits360.model.Orden;
import java.util.List;

public interface OrdenRepository {
    void getOrdenes(Callback<List<Orden>> callback);

    /** Snapshot de Room sin red: pintado inmediato. Vacio = no hay cache. */
    void getOrdenesDeCache(Callback<List<Orden>> callback);

    void getOrden(String id, Callback<Orden> callback);
    void getOrdenesByVehiculo(String vehiculoId, Callback<List<Orden>> callback);
}
