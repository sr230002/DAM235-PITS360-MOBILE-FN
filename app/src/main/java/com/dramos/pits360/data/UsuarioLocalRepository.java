package com.dramos.pits360.data;

import android.content.Context;
import android.util.Log;

import com.dramos.pits360.data.dao.UsuarioDao;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.UserEntity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Guarda el usuario en la base local (Room) tras un registro exitoso en la API.
 * La escritura nunca bloquea al usuario: va a un executor y los fallos solo se registran.
 */
public class UsuarioLocalRepository {

    private static final String TAG = "UsuarioLocalRepository";
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    // Compartido entre instancias: un hilo por repositorio se filtra al recrear la pantalla.
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private final Context appContext;

    public UsuarioLocalRepository(Context context) {
        this.appContext = context.getApplicationContext();
    }

    /**
     * @param email    correo del usuario; se guarda normalizado (trim + minusculas).
     * @param nombre   nombre completo.
     * @param password contraseña en claro: solo se guarda su hash SHA-256.
     * @param rol      rol devuelto por la API ("cliente" si no llega).
     */
    public void guardar(String email, String nombre, String password, String rol, String telefono) {
        UserEntity entity = new UserEntity(
                normalizarEmail(email),
                nombre == null ? "" : nombre.trim(),
                hashPassword(password),
                (rol == null || rol.isEmpty()) ? "cliente" : rol,
                0,
                telefono,
                null,
                null);
        IO.execute(() -> {
            try {
                // La BD se abre aqui: el primer acceso a disco no cae en el hilo principal.
                AppDatabase.getInstance(appContext).usuarioDao().upsert(entity);
            } catch (Exception e) {
                // La API ya acepto el registro: un fallo local no debe frenar la navegacion.
                Log.e(TAG, "No se pudo guardar el usuario local", e);
            }
        });
    }

    /** Actualiza la fila local tras un cambio de perfil aceptado por la API. */
    public void actualizarPerfil(String email, String nombre, String passwordNueva, String rol) {
        actualizarPerfil(email, nombre, null, null, null, passwordNueva, rol);
    }

    /**
     * Actualiza la fila local (crea si no existe) tras un cambio de perfil aceptado por la API.
     * Los campos que llegan en null no pisan el valor ya guardado.
     */
    public void actualizarPerfil(String email, String nombre, String telefono, String ciudad,
                                 String fotoUrl, String passwordNueva, String rol) {
        final String correo = normalizarEmail(email);
        final String nombreLimpio = nombre == null ? "" : nombre.trim();
        final String hashNuevo = (passwordNueva == null || passwordNueva.isEmpty())
                ? null
                : hashPassword(passwordNueva);
        final String rolFinal = (rol == null || rol.isEmpty()) ? "cliente" : rol;
        IO.execute(() -> {
            try {
                UsuarioDao dao = AppDatabase.getInstance(appContext).usuarioDao();
                UserEntity actual = dao.getByEmail(correo);
                if (actual == null) {
                    dao.upsert(new UserEntity(correo, nombreLimpio, hashNuevo == null ? "" : hashNuevo,
                            rolFinal, 0, telefono, ciudad, fotoUrl));
                } else {
                    if (!nombreLimpio.isEmpty()) {
                        actual.setNombre(nombreLimpio);
                    }
                    if (hashNuevo != null) {
                        actual.setPasswordHash(hashNuevo);
                    }
                    if (telefono != null) {
                        actual.setTelefono(telefono);
                    }
                    if (ciudad != null) {
                        actual.setCiudad(ciudad);
                    }
                    if (fotoUrl != null) {
                        actual.setFotoUrl(fotoUrl);
                    }
                    dao.upsert(actual);
                }
            } catch (Exception e) {
                Log.e(TAG, "No se pudo actualizar el usuario local", e);
            }
        });
    }

    /** SHA-256 en hexadecimal (minusculas) de la contraseña. */
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((password == null ? "" : password).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(HEX[(b >> 4) & 0x0F]).append(HEX[b & 0x0F]);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 esta garantizado en Android; si falla, la fila local no se puede hashear.
            Log.e(TAG, "SHA-256 no disponible", e);
            return "";
        }
    }

    public static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
