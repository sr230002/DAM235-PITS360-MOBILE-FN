package com.dramos.pits360.model;

/** Horario de disponibilidad de un taller para una fecha. */
public class Slot {
    public String hora;
    public boolean disponible;

    public Slot() {}

    public Slot(String hora, boolean disponible) {
        this.hora = hora;
        this.disponible = disponible;
    }
}
