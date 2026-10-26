package com.dramos.pits360.data.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

/**
 * Clave del "recordar usuario" cifrada con Android Keystore.
 * Si el Keystore falla (dispositivo raro) degrada a no guardar en vez de crashear.
 */
public class CredencialesStore {

    private static final String TAG = "CredencialesStore";
    private static final String PREFS_NAME = "pits360_creds";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PASSWORD = "password";

    private final Context context;
    @Nullable
    private SharedPreferences prefs;
    private boolean roto;

    public CredencialesStore(Context context) {
        this.context = context.getApplicationContext();
    }

    // shortcut: password cifrada con Keystore para remember-me; upgrade a refresh token cuando la API lo soporte.
    @Nullable
    private SharedPreferences prefs() {
        if (prefs != null) {
            return prefs;
        }
        if (roto) {
            return null;
        }
        try {
            MasterKey key = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            prefs = EncryptedSharedPreferences.create(context, PREFS_NAME, key,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            // Clave del Keystore inservible: se descarta el archivo y se sigue sin recordar.
            Log.w(TAG, "Keystore no disponible: no se guardan credenciales", e);
            roto = true;
            context.deleteSharedPreferences(PREFS_NAME);
        }
        return prefs;
    }

    public void guardar(String email, String password) {
        SharedPreferences p = prefs();
        if (p == null) {
            return;
        }
        try {
            p.edit().putString(KEY_EMAIL, email).putString(KEY_PASSWORD, password).apply();
        } catch (RuntimeException e) {
            Log.w(TAG, "No se pudo cifrar la credencial", e);
            limpiar();
        }
    }

    /** Clave guardada para ese email, o null si no hay o no coincide. */
    @Nullable
    public String passwordDe(@Nullable String email) {
        SharedPreferences p = prefs();
        if (p == null || email == null) {
            return null;
        }
        try {
            if (!email.equals(p.getString(KEY_EMAIL, null))) {
                return null;
            }
            return p.getString(KEY_PASSWORD, null);
        } catch (RuntimeException e) {
            Log.w(TAG, "No se pudo leer la credencial", e);
            limpiar();
            return null;
        }
    }

    public boolean tieneCredenciales() {
        SharedPreferences p = prefs();
        if (p == null) {
            return false;
        }
        try {
            String email = p.getString(KEY_EMAIL, null);
            String password = p.getString(KEY_PASSWORD, null);
            return email != null && !email.isEmpty() && password != null && !password.isEmpty();
        } catch (RuntimeException e) {
            Log.w(TAG, "No se pudo leer la credencial", e);
            limpiar();
            return false;
        }
    }

    public void limpiar() {
        if (prefs != null) {
            try {
                prefs.edit().clear().apply();
                return;
            } catch (RuntimeException e) {
                Log.w(TAG, "No se pudo limpiar la credencial", e);
                prefs = null;
                roto = true;
            }
        }
        context.deleteSharedPreferences(PREFS_NAME);
    }
}
