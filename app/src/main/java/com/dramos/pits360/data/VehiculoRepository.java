package com.dramos.pits360.data;

import com.dramos.pits360.model.Vehiculo;
import java.util.List;

public interface VehiculoRepository {
    void getVehiculos(Callback<List<Vehiculo>> callback);

    /** Snapshot de Room sin red: pintado inmediato. Vacio = no hay cache. */
    void getVehiculosDeCache(Callback<List<Vehiculo>> callback);

    void getVehiculo(String id, Callback<Vehiculo> callback);
    void crear(Vehiculo vehiculo, Callback<Vehiculo> callback);

    /**
     * Actualiza un vehiculo. Offline-first: la escritura local siempre ocurre y la
     * fila queda PENDING_UPDATE hasta que el API la confirma (SYNCED).
     */
    default void actualizar(Vehiculo vehiculo, Callback<Vehiculo> callback) {
        callback.onError("Actualizar no soportado");
    }

    /**
     * Elimina un vehiculo. Offline-first: la fila queda PENDING_DELETE (tumba) y se
     * borra fisicamente cuando el API confirma el DELETE.
     */
    default void eliminar(String id, Callback<Void> callback) {
        callback.onError("Eliminar no soportado");
    }

    /** Cambios pendientes de subir. Bloqueante: llamar fuera del hilo principal. */
    default int contarPendientes() {
        return 0;
    }

    /** Sube los cambios pendientes. La respuesta es la cantidad subida. */
    default void subirPendientes(Callback<Integer> callback) {
        callback.onSuccess(0);
    }

    /** Actualiza solo la foto de un vehiculo. */
    default void actualizarFoto(String id, String fotoUrl, String fotoLocalPath,
                                Callback<Vehiculo> callback) {
        callback.onError("actualizarFoto no soportado");
    }
}
