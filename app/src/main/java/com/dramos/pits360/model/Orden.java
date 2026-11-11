package com.dramos.pits360.model;

public class Orden {
    public String id;
    public String numero;
    public String estado;
    public Vehiculo vehiculo;
    public Taller taller;
    public String fecha;
    public double total;
    public String tecnicoId;
    public String tallerId;
    public String usuarioId;
    public String vehiculoId;
    public String servicioId;
    public String citaId;
    public String nota;
    public String trabajos;
    public String metodoPago;
    public Integer avance;

    public Orden() {}

    public Orden(String id, String numero, String estado, Vehiculo vehiculo, Taller taller, String fecha, double total) {
        this.id = id;
        this.numero = numero;
        this.estado = estado;
        this.vehiculo = vehiculo;
        this.taller = taller;
        this.fecha = fecha;
        this.total = total;
    }
}
