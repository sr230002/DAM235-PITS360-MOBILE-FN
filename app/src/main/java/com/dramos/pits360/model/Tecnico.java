package com.dramos.pits360.model;

public class Tecnico {
    public String id;
    public String nombre;
    public String email;
    public String telefono;
    public String tallerId;

    public Tecnico() {}

    public Tecnico(String id, String nombre, String email, String telefono, String tallerId) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.telefono = telefono;
        this.tallerId = tallerId;
    }
}
