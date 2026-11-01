package com.dramos.pits360.data;

import com.dramos.pits360.model.Cita;
import java.util.List;

public interface CitaRepository {

    /** El servidor rechaza el slot cuando otro cliente lo tomó primero. */
    String SLOT_OCUPADO = "Ese horario ya está ocupado";
    String SIN_CONEXION = "Sin conexión";

    void getCitas(Callback<List<Cita>> callback);

    /** Snapshot de Room sin red: pintado inmediato. Vacio = no hay cache. */
    void getCitasDeCache(Callback<List<Cita>> callback);

    void crear(Cita cita, Callback<Cita> callback);

    /**
     * Vacia la cache de citas. Al cambiar de sesion sobra: las citas guardadas
     * pueden ser de otro usuario u otro taller y el backend responde 403.
     */
    void limpiarCache();
}
