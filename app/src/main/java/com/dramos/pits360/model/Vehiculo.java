package com.dramos.pits360.model;

public class Vehiculo {
    public String id;
    public String placa;
    public String marca;
    public String modelo;
    public int anio;
    public int kilometraje;
    /** Descripcion comercial del modelo, tal cual la pinta el blueprint (C2/C3). */
    public String descripcion;
    /** GASOLINA|DIESEL|ELECTRICO|HIBRIDO; null si no se registro. */
    public String combustible;
    public String vin;

    public Vehiculo() {}

    public Vehiculo(String id, String placa, String marca, String modelo, int anio, int kilometraje) {
        this(id, placa, marca, modelo, anio, kilometraje, null);
    }

    public Vehiculo(String id, String placa, String marca, String modelo, int anio, int kilometraje,
                    String descripcion) {
        this.id = id;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.anio = anio;
        this.kilometraje = kilometraje;
        this.descripcion = descripcion;
    }
}
