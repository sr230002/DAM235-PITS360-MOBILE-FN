package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "servicios")
public class ServicioEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String nombre;
    public String descripcion;
    public double precio;
    public int duracion;

    @ColumnInfo(name = "taller_id")
    @Nullable public String tallerId;

    @ColumnInfo(name = "foto_url")
    @Nullable public String fotoUrl;

    @Nullable public String categoria;

    @ColumnInfo(name = "activo", defaultValue = "1")
    public boolean activo = true;

    public ServicioEntity() {}

    public ServicioEntity(String id, String nombre, String descripcion, double precio, int duracion) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.duracion = duracion;
    }
}
