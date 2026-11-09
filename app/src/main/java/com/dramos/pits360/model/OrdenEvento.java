package com.dramos.pits360.model;

public class OrdenEvento {
    public String id;
    public String ordenId;
    public String estado;
    public String nota;
    public String usuarioId;
    public String fecha;

    public OrdenEvento() {}

    public OrdenEvento(String id, String ordenId, String estado, String nota,
                       String usuarioId, String fecha) {
        this.id = id;
        this.ordenId = ordenId;
        this.estado = estado;
        this.nota = nota;
        this.usuarioId = usuarioId;
        this.fecha = fecha;
    }
}
