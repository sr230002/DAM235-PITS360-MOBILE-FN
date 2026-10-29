package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "vehiculos")
public class VehiculoEntity {
    public static final String SYNCED = "SYNCED";
    public static final String PENDING_CREATE = "PENDING_CREATE";
    public static final String PENDING_UPDATE = "PENDING_UPDATE";
    public static final String PENDING_DELETE = "PENDING_DELETE";

    @PrimaryKey
    @NonNull
    public String id;
    public String placa;
    public String marca;
    public String modelo;
    public int anio;
    public int kilometraje;

    @ColumnInfo(name = "estado_sincronizacion")
    @NonNull
    public String estadoSincronizacion = SYNCED;

    @ColumnInfo(name = "actualizado_en")
    public long actualizadoEn;

    /**
     * Gson (API) no ejecuta inicializadores y puede dejar nulls en columnas NOT NULL.
     * Se llama antes de insertar cualquier fila venida del servidor.
     */
    public void sanear() {
        if (id == null) id = "";
        if (placa == null) placa = "";
        if (marca == null) marca = "";
        if (modelo == null) modelo = "";
        if (estadoSincronizacion == null) estadoSincronizacion = SYNCED;
    }

    /** Igual que {@link #sanear()} y, si el servidor no manda dueño, le pone el actual. */
    public void sanear(String usuarioPorDefecto) {
        sanear();
        if (usuarioId == null) usuarioId = usuarioPorDefecto;
    }

    @ColumnInfo(name = "usuario_id")
    @Nullable
    public String usuarioId;

    @ColumnInfo(name = "foto_url")
    @Nullable
    public String fotoUrl;

    @ColumnInfo(name = "foto_local_path")
    @Nullable
    public String fotoLocalPath;

    /** GASOLINA|DIESEL|ELECTRICO|HIBRIDO; null en filas viejas. */
    @Nullable
    public String combustible;

    @Nullable
    public String vin;

    public VehiculoEntity() {}

    public VehiculoEntity(String id, String placa, String marca, String modelo, int anio, int kilometraje) {
        this(id, placa, marca, modelo, anio, kilometraje, SYNCED, 0L, null, null);
    }

    public VehiculoEntity(String id, String placa, String marca, String modelo, int anio, int kilometraje,
                          String estadoSincronizacion, long actualizadoEn) {
        this(id, placa, marca, modelo, anio, kilometraje, estadoSincronizacion, actualizadoEn, null, null);
    }

    public VehiculoEntity(String id, String placa, String marca, String modelo, int anio, int kilometraje,
                          String estadoSincronizacion, long actualizadoEn, String fotoUrl, String fotoLocalPath) {
        this.id = id;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.anio = anio;
        this.kilometraje = kilometraje;
        this.estadoSincronizacion = estadoSincronizacion;
        this.actualizadoEn = actualizadoEn;
        this.fotoUrl = fotoUrl;
        this.fotoLocalPath = fotoLocalPath;
    }

    public String getEstadoSincronizacion() {
        return estadoSincronizacion;
    }

    public void setEstadoSincronizacion(String estadoSincronizacion) {
        this.estadoSincronizacion = estadoSincronizacion;
    }

    public long getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(long actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }

    public String getFotoLocalPath() {
        return fotoLocalPath;
    }

    public void setFotoLocalPath(String fotoLocalPath) {
        this.fotoLocalPath = fotoLocalPath;
    }

    public String getCombustible() {
        return combustible;
    }

    public void setCombustible(String combustible) {
        this.combustible = combustible;
    }

    public String getVin() {
        return vin;
    }

    public void setVin(String vin) {
        this.vin = vin;
    }
}
