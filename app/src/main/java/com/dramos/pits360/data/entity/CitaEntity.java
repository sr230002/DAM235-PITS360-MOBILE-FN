package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "citas")
public class CitaEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String fecha;
    public String hora;
    public String estado;
    public String vehiculoId;
    public String tallerId;

    @ColumnInfo(name = "usuario_id")
    @Nullable public String usuarioId;

    @ColumnInfo(name = "servicio_id")
    @Nullable public String servicioId;

    /** Estado de la OT enlazada; la API lo manda junto con la cita. */
    @ColumnInfo(name = "estado_orden")
    @Nullable public String estadoOrden;

    @ColumnInfo(name = "orden_id")
    @Nullable public String ordenId;

    /** Foto de perfil del cliente: la manda la API con la cita. */
    @ColumnInfo(name = "cliente_foto_url")
    @Nullable public String clienteFotoUrl;

    public CitaEntity() {}

    public CitaEntity(String id, String fecha, String hora, String estado, String vehiculoId, String tallerId) {
        this.id = id;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
        this.vehiculoId = vehiculoId;
        this.tallerId = tallerId;
    }
}
