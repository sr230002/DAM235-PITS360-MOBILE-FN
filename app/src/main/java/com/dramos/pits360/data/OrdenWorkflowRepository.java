package com.dramos.pits360.data;

import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Tecnico;

import java.util.List;

/**
 * Operaciones del ciclo de vida de la orden. Todas escriben en la API y reflejan
 * la respuesta en Room; un error HTTP nunca borra la cache local.
 */
public interface OrdenWorkflowRepository {

    void convertirCita(String citaId, String tecnicoId, Callback<Orden> callback);

    void asignarTecnico(String ordenId, String tecnicoId, Callback<Orden> callback);

    void avanzar(String ordenId, String estado, String nota, Callback<Orden> callback);

    /** Agrega una nota sin cambiar de estado (409 fuera de ASIGNADA/EN_PROCESO). */
    void nota(String ordenId, String texto, Callback<Orden> callback);

    void pagar(String ordenId, String metodo, double monto, String referencia, Callback<Orden> callback);

    void cerrar(String ordenId, Callback<Orden> callback);

    void cancelar(String ordenId, String nota, Callback<Orden> callback);

    void eventos(String ordenId, Callback<List<OrdenEvento>> callback);

    /** Tecnicos del taller (GET /usuarios?rol=tecnico&tallerId=...). tallerId null = todos. */
    void tecnicos(String tallerId, Callback<List<Tecnico>> callback);
}
