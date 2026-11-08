package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "horarios")
public class HorarioEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @ColumnInfo(name = "taller_id")
    @NonNull
    public String tallerId;

    @ColumnInfo(name = "dia_semana")
    public int diaSemana;

    @ColumnInfo(name = "hora_inicio")
    @NonNull
    public String horaInicio;

    @ColumnInfo(name = "hora_fin")
    @NonNull
    public String horaFin;

    public boolean activo;

    public HorarioEntity() {}

    public HorarioEntity(@NonNull String id, @NonNull String tallerId, int diaSemana,
                         @NonNull String horaInicio, @NonNull String horaFin, boolean activo) {
        this.id = id;
        this.tallerId = tallerId;
        this.diaSemana = diaSemana;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.activo = activo;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    @NonNull
    public String getTallerId() {
        return tallerId;
    }

    public void setTallerId(@NonNull String tallerId) {
        this.tallerId = tallerId;
    }

    public int getDiaSemana() {
        return diaSemana;
    }

    public void setDiaSemana(int diaSemana) {
        this.diaSemana = diaSemana;
    }

    @NonNull
    public String getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(@NonNull String horaInicio) {
        this.horaInicio = horaInicio;
    }

    @NonNull
    public String getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(@NonNull String horaFin) {
        this.horaFin = horaFin;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
