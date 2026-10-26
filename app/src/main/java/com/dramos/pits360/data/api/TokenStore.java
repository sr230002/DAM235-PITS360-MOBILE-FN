package com.dramos.pits360.data.api;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStore {

    private static final String PREFS_NAME = "pits360_prefs";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NOMBRE = "user_nombre";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_ROL = "user_rol";
    private static final String KEY_USER_FOTO_URL = "user_foto_url";
    private static final String KEY_USER_TELEFONO = "user_telefono";
    private static final String KEY_USER_CIUDAD = "user_ciudad";
    private static final String KEY_USER_TALLER_ID = "user_taller_id";
    private static final String KEY_REMEMBERED_EMAIL = "remembered_email";
    private static final String KEY_REMEMBER = "remember_session";
    private static final String KEY_LAST_SYNC = "last_sync_at";
    private static final String KEY_LOGOUT_EXPLICITO = "logout_explicito";

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public void saveProfile(String id, String nombre, String email, String rol) {
        saveProfile(id, nombre, email, rol, null);
    }

    public void saveProfile(String id, String nombre, String email, String rol, String fotoUrl) {
        saveProfile(id, nombre, email, rol, fotoUrl, null, null, null);
    }

    /**
     * Guarda el perfil del usuario. Un campo null conserva el valor ya guardado
     * (no hay forma de borrarlo a proposito).
     */
    public void saveProfile(String id, String nombre, String email, String rol, String fotoUrl,
                            String telefono, String ciudad, String tallerId) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_USER_ID, id)
                .putString(KEY_USER_NOMBRE, nombre)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_ROL, rol);
        if (fotoUrl != null) {
            editor.putString(KEY_USER_FOTO_URL, fotoUrl);
        }
        if (telefono != null) {
            editor.putString(KEY_USER_TELEFONO, telefono);
        }
        if (ciudad != null) {
            editor.putString(KEY_USER_CIUDAD, ciudad);
        }
        if (tallerId != null) {
            editor.putString(KEY_USER_TALLER_ID, tallerId);
        }
        editor.apply();
    }

    public String getUserId() { return prefs.getString(KEY_USER_ID, null); }
    public String getUserNombre() { return prefs.getString(KEY_USER_NOMBRE, null); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, null); }
    public String getUserRol() { return prefs.getString(KEY_USER_ROL, null); }

    /** Solo admin y super_admin pueden leer GET /usuarios (técnicos). */
    public boolean isAdmin() {
        return "admin".equalsIgnoreCase(getUserRol())
                || "super_admin".equalsIgnoreCase(getUserRol());
    }

    public boolean isTecnico() { return "tecnico".equalsIgnoreCase(getUserRol()); }

    /** URL remota de la foto de perfil o, sin red, la ruta local de la copia. */
    public String getUserFotoUrl() { return prefs.getString(KEY_USER_FOTO_URL, null); }

    public String getUserTelefono() { return prefs.getString(KEY_USER_TELEFONO, null); }
    public String getUserCiudad() { return prefs.getString(KEY_USER_CIUDAD, null); }
    public String getTallerId() { return prefs.getString(KEY_USER_TALLER_ID, null); }

    // Aliases para Lote 4 (nombres alternativos probables)
    public String getUserName() { return getUserNombre(); }
    public String getUserEmail2() { return getUserEmail(); }
    public String getUserRole() { return getUserRol(); }

    public void save(String key, String value) { prefs.edit().putString(key, value).apply(); }
    public String get(String key) { return prefs.getString(key, null); }

    /** Marca de tiempo (millis) de la ultima sincronizacion completa con exito. */
    public void saveLastSync(long millis) { prefs.edit().putLong(KEY_LAST_SYNC, millis).apply(); }

    public long getLastSyncAt() { return prefs.getLong(KEY_LAST_SYNC, 0L); }

    /** Sesion activa: hay token guardado (no basta con que exista la clave). */
    public boolean hasSession() {
        String token = getToken();
        return token != null && !token.isEmpty();
    }

    /** Email recordado, para prellenar el login. */
    public String getRememberedEmail() { return prefs.getString(KEY_REMEMBERED_EMAIL, null); }

    /** El switch "recordar" solo decide si el token se conserva al cerrar sesion. */
    public void setRemember(boolean remember) {
        prefs.edit().putBoolean(KEY_REMEMBER, remember).apply();
    }

    public boolean isRemember() {
        if (prefs.contains(KEY_REMEMBER)) {
            return prefs.getBoolean(KEY_REMEMBER, false);
        }
        // Sin flag explicito: el switch "recordar" ya venia guardando el email.
        String email = getRememberedEmail();
        return email != null && !email.isEmpty();
    }

    /** Logout deliberado: el splash NO auto-loguea; login prellenado. */
    public void marcarLogoutExplicito() { prefs.edit().putBoolean(KEY_LOGOUT_EXPLICITO, true).apply(); }

    public boolean isLogoutExplicito() { return prefs.getBoolean(KEY_LOGOUT_EXPLICITO, false); }

    public void limpiarLogoutExplicito() { prefs.edit().remove(KEY_LOGOUT_EXPLICITO).apply(); }

    /** clear() no toca el flag de logout: solo lo consume el splash o un login correcto. */
    public void clear() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_NOMBRE)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_ROL)
                .remove(KEY_USER_FOTO_URL)
                .remove(KEY_USER_TELEFONO)
                .remove(KEY_USER_CIUDAD)
                .remove(KEY_USER_TALLER_ID)
                .remove(KEY_LAST_SYNC)
                .apply();
    }
}
