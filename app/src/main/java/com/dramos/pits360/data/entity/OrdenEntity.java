package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "ordenes")
public class OrdenEntity {
    @PrimaryKey
    @NonNull
    public String id;
    @Nullable public String numero;
    @Nullable public String estado;
    @Nullable public String vehiculoId;
    @Nullable public String tallerId;
    @Nullable public String fecha;
    public double total;
    @Nullable public String tecnicoId;
    @Nullable public String citaId;
    @Nullable public String nota;
    @Nullable public String trabajos;
    @Nullable public String metodoPago;
    public Integer avance;

    @ColumnInfo(name = "usuario_id")
    @Nullable public String usuarioId;

    @ColumnInfo(name = "servicio_id")
    @Nullable public String servicioId;

    public OrdenEntity() {}

    public OrdenEntity(String id, String numero, String estado, String vehiculoId, String tallerId, String fecha, double total) {
        this.id = id;
        this.numero = numero;
        this.estado = estado;
        this.vehiculoId = vehiculoId;
        this.tallerId = tallerId;
        this.fecha = fecha;
        this.total = total;
    }
}
