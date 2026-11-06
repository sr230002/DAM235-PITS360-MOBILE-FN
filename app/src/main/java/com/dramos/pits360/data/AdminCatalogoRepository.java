package com.dramos.pits360.data;

import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.api.dto.SlotDto;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;

import java.io.File;
import java.util.List;

/**
 * Escrituras del catalogo admin. Usa las entidades de Room como contrato:
 * TallerEntity y ServicioEntity ya llevan tallerId/fotoUrl/activo, que los
 * modelos de solo lectura (Taller/Servicio) no exponen.
 * Tecnico se crea con TecnicoRequestDto porque necesita password.
 */
public interface AdminCatalogoRepository {

    void crearTaller(TallerEntity taller, Callback<TallerEntity> callback);

    void actualizarTaller(String id, TallerEntity taller, Callback<TallerEntity> callback);

    void subirFotoTaller(String id, File foto, Callback<TallerEntity> callback);

    void crearServicio(ServicioEntity servicio, Callback<ServicioEntity> callback);

    void actualizarServicio(String id, ServicioEntity servicio, Callback<ServicioEntity> callback);

    void subirFotoServicio(String id, File foto, Callback<ServicioEntity> callback);

    void crearTecnico(TecnicoRequestDto tecnico, Callback<TecnicoEntity> callback);

    void actualizarTecnico(String id, TecnicoRequestDto tecnico, Callback<TecnicoEntity> callback);

    void listarTecnicos(String tallerId, Callback<List<TecnicoEntity>> callback);

    void listarHorarios(String tallerId, Callback<List<HorarioDto>> callback);

    void guardarHorarios(String tallerId, List<HorarioDto> horarios,
                         Callback<List<HorarioDto>> callback);

    void disponibilidad(String tallerId, String fecha, String servicioId,
                        Callback<List<SlotDto>> callback);
}
