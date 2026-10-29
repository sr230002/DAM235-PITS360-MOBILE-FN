package com.dramos.pits360.data.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "usuarios")
public class UserEntity {
    @PrimaryKey
    @NonNull
    public String email;

    @ColumnInfo(name = "nombre_completo")
    @NonNull
    public String nombre;

    @ColumnInfo(name = "password")
    @NonNull
    public String passwordHash;

    @NonNull
    public String rol;

    @ColumnInfo(name = "pendiente_sincronizacion")
    public int pendienteSincronizacion;

    @Nullable

    public String telefono;

    @Nullable

    public String ciudad;

    @ColumnInfo(name = "foto_url")
    @Nullable
    public String fotoUrl;

    public UserEntity() {}

    public UserEntity(String email, String nombre, String passwordHash, String rol, int pendienteSincronizacion) {
        this(email, nombre, passwordHash, rol, pendienteSincronizacion, null, null, null);
    }

    public UserEntity(String email, String nombre, String passwordHash, String rol, int pendienteSincronizacion,
                      String telefono, String ciudad, String fotoUrl) {
        this.email = email;
        this.nombre = nombre;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.pendienteSincronizacion = pendienteSincronizacion;
        this.telefono = telefono;
        this.ciudad = ciudad;
        this.fotoUrl = fotoUrl;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public int getPendienteSincronizacion() {
        return pendienteSincronizacion;
    }

    public void setPendienteSincronizacion(int pendienteSincronizacion) {
        this.pendienteSincronizacion = pendienteSincronizacion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }
}
