package com.dramos.pits360.data;

import com.dramos.pits360.model.Slot;

import java.util.List;

/** Slots libres/ocupados de un taller. Solo lectura: no escribe en Room. */
public interface DisponibilidadRepository {

    void disponibilidad(String tallerId, String fecha, String servicioId,
                        Callback<List<Slot>> callback);
}
