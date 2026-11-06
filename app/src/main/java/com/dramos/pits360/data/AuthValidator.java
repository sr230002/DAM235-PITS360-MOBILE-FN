package com.dramos.pits360.data;

import android.util.Patterns;

import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/**
 * Validaciones de los formularios de autenticación.
 * Cada método devuelve null cuando el valor es válido, o el mensaje de error si no lo es.
 */
public final class AuthValidator {

    private static final String MSG_EMAIL = "Correo electrónico inválido";
    private static final String MSG_PASSWORD = "La contraseña debe tener al menos 8 caracteres";
    private static final String MSG_NOMBRE = "El nombre debe tener al menos 7 caracteres";
    private static final String MSG_CONFIRMACION = "Las contraseñas no coinciden";

    // android.util.Patterns no existe en tests JVM (android.jar stub): patrón propio de respaldo.
    private static final Pattern EMAIL_FALLBACK_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern EMAIL_PATTERN = resolveEmailPattern();

    private static Pattern resolveEmailPattern() {
        Pattern platform = Patterns.EMAIL_ADDRESS;
        return platform != null ? platform : EMAIL_FALLBACK_PATTERN;
    }

    private AuthValidator() {
    }

    @Nullable
    public static String validarEmail(@Nullable String email) {
        if (email == null) {
            return MSG_EMAIL;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches() ? null : MSG_EMAIL;
    }

    @Nullable
    public static String validarPassword(@Nullable String password) {
        if (password == null || password.length() < 8) {
            return MSG_PASSWORD;
        }
        return null;
    }

    @Nullable
    public static String validarNombre(@Nullable String nombre) {
        if (nombre == null || nombre.trim().length() < 7) {
            return MSG_NOMBRE;
        }
        return null;
    }

    @Nullable
    public static String validarConfirmacion(@Nullable String password, @Nullable String confirmacion) {
        if (password == null || !password.equals(confirmacion)) {
            return MSG_CONFIRMACION;
        }
        return null;
    }
}