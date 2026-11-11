package com.dramos.pits360.model;

public class Servicio {
    public String id;
    public String nombre;
    public String descripcion;
    public double precio;
    public int duracion;
    public String tallerId;
    public String categoria;
    public String fotoUrl;
    public boolean activo = true;

    public Servicio() {}

    public Servicio(String id, String nombre, String descripcion, double precio, int duracion) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.duracion = duracion;
    }
}
