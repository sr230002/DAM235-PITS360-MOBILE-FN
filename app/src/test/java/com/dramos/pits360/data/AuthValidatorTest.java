package com.dramos.pits360.data;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class AuthValidatorTest {

    @Test
    public void emailSinArrobaEsInvalido() {
        assertNotNull(AuthValidator.validarEmail("ana.pits360.com"));
    }

    @Test
    public void passwordCortoEsInvalido() {
        assertNotNull(AuthValidator.validarPassword("abc1234"));
    }

    @Test
    public void passwordConCaracteresEspecialesEsValido() {
        assertNull(AuthValidator.validarPassword("Usuario2026$"));
    }

    @Test
    public void nombreCortoEsInvalido() {
        assertNotNull(AuthValidator.validarNombre("Ana P"));
        assertNotNull(AuthValidator.validarNombre("Ana"));
    }

    @Test
    public void confirmacionDistintaEsInvalida() {
        assertNotNull(AuthValidator.validarConfirmacion("pits360abc", "pits360xyz"));
    }

    @Test
    public void datosValidosNoDevuelvenError() {
        assertNull(AuthValidator.validarEmail("ana@pits360.com"));
        assertNull(AuthValidator.validarPassword("pits360abc"));
        assertNull(AuthValidator.validarNombre("Ana María López"));
        assertNull(AuthValidator.validarConfirmacion("pits360abc", "pits360abc"));
    }
}