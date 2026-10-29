package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "tecnicos")
public class TecnicoEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String nombre;

    @NonNull
    public String email;

    @Nullable
    public String telefono;

    @ColumnInfo(name = "taller_id")
    @Nullable
    public String tallerId;

    public TecnicoEntity() {}

    public TecnicoEntity(@NonNull String id, @NonNull String nombre, @NonNull String email,
                         @Nullable String telefono, @Nullable String tallerId) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.tallerId = tallerId;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    @NonNull
    public String getNombre() {
        return nombre;
    }

    public void setNombre(@NonNull String nombre) {
        this.nombre = nombre;
    }

    @NonNull
    public String getEmail() {
        return email;
    }

    public void setEmail(@NonNull String email) {
        this.email = email;
    }

    @Nullable
    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(@Nullable String telefono) {
        this.telefono = telefono;
    }

    @Nullable
    public String getTallerId() {
        return tallerId;
    }

    public void setTallerId(@Nullable String tallerId) {
        this.tallerId = tallerId;
    }
}
