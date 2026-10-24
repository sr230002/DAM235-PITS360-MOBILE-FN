package com.dramos.pits360.data.api.dto;

/** Body de POST /ordenes/{id}/pago. metodo: EFECTIVO | TRANSFERENCIA. */
public class PagoRequestDto {
    public String metodo;
    public double monto;
    public String referencia;

    public PagoRequestDto(String metodo, double monto, String referencia) {
        this.metodo = metodo;
        this.monto = monto;
        this.referencia = referencia;
    }
}
