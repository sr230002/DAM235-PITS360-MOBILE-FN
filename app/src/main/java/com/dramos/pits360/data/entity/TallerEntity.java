package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "talleres")
public class TallerEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String nombre;
    public String direccion;
    public String telefono;
    public double rating;
    public double latitud;
    public double longitud;

    @ColumnInfo(name = "foto_url")
    @Nullable public String fotoUrl;

    @Nullable public String descripcion;

    @Nullable public String ciudad;

    @ColumnInfo(name = "activo", defaultValue = "1")
    public boolean activo = true;

    public TallerEntity() {}

    public TallerEntity(String id, String nombre, String direccion, String telefono, double rating, double latitud, double longitud) {
        this.id = id;
        this.nombre = nombre;
        this.direccion = direccion;
        this.telefono = telefono;
        this.rating = rating;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }
}
