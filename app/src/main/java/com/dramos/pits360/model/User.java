package com.dramos.pits360.model;

public class User {
    public String id;
    public String nombre;
    public String email;
    public String rol;
    public String telefono;
    public String fotoUrl;
    public String tallerId;

    public User() {}

    public User(String id, String nombre, String email, String rol) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.rol = rol;
    }
}
