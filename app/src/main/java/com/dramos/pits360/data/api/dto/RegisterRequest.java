package com.dramos.pits360.data.api.dto;

/**
 * Body del registro con contraseña en claro (el backend no cifra este campo).
 */
public class RegisterRequest {
    public String nombre;
    public String email;
    public String password;
    public String telefono;
    public String rol;
}
