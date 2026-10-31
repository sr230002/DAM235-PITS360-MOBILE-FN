package com.dramos.pits360.model;

public class Taller {
    public String id;
    public String nombre;
    public String direccion;
    public String telefono;
    public String ciudad;
    public double rating;
    public double latitud;
    public double longitud;
    public String fotoUrl;
    public String descripcion;
    public boolean activo = true;

    public Taller() {}

    public Taller(String id, String nombre, String direccion, String telefono, double rating) {
        this(id, nombre, direccion, telefono, rating, 0, 0);
    }

    public Taller(String id, String nombre, String direccion, String telefono, double rating,
            double latitud, double longitud) {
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
