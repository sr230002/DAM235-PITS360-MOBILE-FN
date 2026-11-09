package com.dramos.pits360.model;

public class Cita {
    public String id;
    public String fecha;
    public String hora;
    public String estado;
    public Vehiculo vehiculo;
    public Taller taller;
    public String usuarioId;
    /** Servicio reservado; el servidor lo valida contra el taller. */
    public String servicioId;
    /** Precio del servicio resuelto desde Room (0 si no existe). */
    public double precio;
    // Campos de la fila "ListItem/CitaAdmin" del blueprint D1 (cliente, servicio, ubicacion).
    public String cliente;
    public String servicio;
    public String bahia;
    /** Estado real de la orden cuando la cita ya se convirtio (null si no hay OT). */
    public String estadoOrden;
    /** Id de la OT generada al convertir la cita (null si no hay OT). */
    public String ordenId;
    /** Foto de perfil del cliente; null si no tiene (el avatar cae a iniciales). */
    public String clienteFotoUrl;

    public Cita() {}

    public Cita(String id, String fecha, String hora, String estado, Vehiculo vehiculo, Taller taller) {
        this.id = id;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
        this.vehiculo = vehiculo;
        this.taller = taller;
    }
}
