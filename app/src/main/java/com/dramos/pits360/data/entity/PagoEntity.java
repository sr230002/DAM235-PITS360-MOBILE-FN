package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pagos")
public class PagoEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @ColumnInfo(name = "orden_id")
    @NonNull
    public String ordenId;

    public double monto;

    @NonNull
    public String metodo;

    @NonNull
    public String estado;

    @Nullable
    public String referencia;

    @ColumnInfo(name = "fecha_pago")
    @NonNull
    public String fechaPago;

    public PagoEntity() {}

    public PagoEntity(@NonNull String id, @NonNull String ordenId, double monto, @NonNull String metodo,
                      @NonNull String estado, @Nullable String referencia, @NonNull String fechaPago) {
        this.id = id;
        this.ordenId = ordenId;
        this.monto = monto;
        this.metodo = metodo;
        this.estado = estado;
        this.referencia = referencia;
        this.fechaPago = fechaPago;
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

    public double getMonto() {
        return monto;
    }

    public void setMonto(double monto) {
        this.monto = monto;
    }

    @NonNull
    public String getMetodo() {
        return metodo;
    }

    public void setMetodo(@NonNull String metodo) {
        this.metodo = metodo;
    }

    @NonNull
    public String getEstado() {
        return estado;
    }

    public void setEstado(@NonNull String estado) {
        this.estado = estado;
    }

    @Nullable
    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(@Nullable String referencia) {
        this.referencia = referencia;
    }

    @NonNull
    public String getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(@NonNull String fechaPago) {
        this.fechaPago = fechaPago;
    }
}
