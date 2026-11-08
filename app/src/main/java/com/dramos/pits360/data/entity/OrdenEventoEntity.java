package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "orden_eventos")
public class OrdenEventoEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @ColumnInfo(name = "orden_id")
    @NonNull
    public String ordenId;

    @NonNull
    public String estado;

    @Nullable
    public String nota;

    @ColumnInfo(name = "usuario_id")
    @Nullable
    public String usuarioId;

    @NonNull
    public String fecha;

    public OrdenEventoEntity() {}

    public OrdenEventoEntity(@NonNull String id, @NonNull String ordenId, @NonNull String estado,
                             @Nullable String nota, @Nullable String usuarioId, @NonNull String fecha) {
        this.id = id;
        this.ordenId = ordenId;
        this.estado = estado;
        this.nota = nota;
        this.usuarioId = usuarioId;
        this.fecha = fecha;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    @NonNull
    public String getOrdenId() {
        return ordenId;
    }

    public void setOrdenId(@NonNull String ordenId) {
        this.ordenId = ordenId;
    }

    @NonNull
    public String getEstado() {
        return estado;
    }

    public void setEstado(@NonNull String estado) {
        this.estado = estado;
    }

    @Nullable
    public String getNota() {
        return nota;
    }

    public void setNota(@Nullable String nota) {
        this.nota = nota;
    }

    @Nullable
    public String getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(@Nullable String usuarioId) {
        this.usuarioId = usuarioId;
    }

    @NonNull
    public String getFecha() {
        return fecha;
    }

    public void setFecha(@NonNull String fecha) {
        this.fecha = fecha;
    }
}
