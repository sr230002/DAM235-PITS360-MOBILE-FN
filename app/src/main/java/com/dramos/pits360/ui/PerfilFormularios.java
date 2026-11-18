package com.dramos.pits360.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.dramos.pits360.data.AuthValidator;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.UsuarioRepositoryImpl;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.databinding.ViewPerfilAccionesBinding;
import com.dramos.pits360.databinding.ViewPerfilDatosBinding;
import com.dramos.pits360.model.User;

/**
 * Formularios compartidos del perfil (cliente, tecnico y admin): edicion en
 * sitio de los datos y cambio de contrasena, con los mismos estilos y reglas.
 */
public final class PerfilFormularios {

    public interface OnDatosGuardados {
        void onDatosGuardados(String nombre, String telefono, String ciudad, String email);
    }

    private PerfilFormularios() {}

    // Datos -----------------------------------------------------------------

    public static void pintarDatos(ViewPerfilDatosBinding b, String nombre, String telefono,
                                   String email, String ciudad) {
        b.tvNombreValor.setText(nombre);
        b.tvTelefonoValor.setText(telefono);
        b.tvEmailValor.setText(email);
        b.tvCiudadValor.setText(ciudad);
    }

    /** Alterna entre la vista de datos y el formulario de edicion. */
    public static void editarDatos(ViewPerfilDatosBinding b, boolean editar, String nombre,
                                   String telefono, String email, String ciudad) {
        b.layoutDatosView.setVisibility(editar ? View.GONE : View.VISIBLE);
        b.layoutDatosEdit.setVisibility(editar ? View.VISIBLE : View.GONE);
        if (!editar) return;
        b.etNombre.setText(nombre);
        b.etTelefono.setText(telefono);
        b.etEmail.setText(email);
        b.etCiudad.setText(ciudad);
    }

    /** Guarda nombre, telefono, ciudad y email con PUT /api/perfil. No pide contrasena. */
    public static void guardarDatos(Fragment f, ViewPerfilDatosBinding b, String fotoRemota,
                                    OnDatosGuardados onGuardado) {
        String nombre = texto(b.etNombre);
        String telefono = texto(b.etTelefono);
        String email = texto(b.etEmail);
        String ciudad = texto(b.etCiudad);

        b.etNombre.setError(null);
        b.etTelefono.setError(null);
        b.etEmail.setError(null);

        String error = AuthValidator.validarNombre(nombre);
        if (error != null) {
            b.etNombre.setError(error);
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.etEmail.setError("Correo electrónico inválido");
            return;
        }
        if (telefono.isEmpty()) {
            b.etTelefono.setError("Ingresa tu teléfono");
            return;
        }

        Context app = f.requireContext().getApplicationContext();
        b.btnGuardarDatos.setEnabled(false);
        new UsuarioRepositoryImpl(app).actualizarPerfil(
                new PerfilRequest(nombre, telefono, ciudad, email, fotoRemota, null, null),
                new Callback<User>() {
                    @Override
                    public void onSuccess(User result) {
                        if (!f.isAdded()) return;
                        b.btnGuardarDatos.setEnabled(true);
                        editarDatos(b, false, nombre, telefono, email, ciudad);
                        if (onGuardado != null) {
                            onGuardado.onDatosGuardados(nombre, telefono, ciudad, email);
                        }
                        toast(f, "Perfil actualizado");
                    }

                    @Override
                    public void onError(String message) {
                        if (!f.isAdded()) return;
                        b.btnGuardarDatos.setEnabled(true);
                        toast(f, message);
                    }
                });
    }

    // Contrasena ------------------------------------------------------------

    /** Muestra u oculta el formulario inline de cambio de clave. */
    public static void mostrarPassword(ViewPerfilAccionesBinding b, boolean visible) {
        b.layoutPasswordEdit.setVisibility(visible ? View.VISIBLE : View.GONE);
        b.btnCambiarPassword.setText(visible ? "Ocultar" : "Cambiar contraseña");
        if (visible) {
            // La clave no se guarda en prefs: el usuario la escribe aqui.
            b.etPassActual.setText("");
        }
    }

    /** Valida el formulario inline y envia las claves con PUT /api/perfil. */
    public static void guardarPassword(Fragment f, ViewPerfilAccionesBinding b, String nombre,
                                       String telefono, String ciudad, String email,
                                       String fotoRemota) {
        String actual = valor(b.etPassActual);
        String nueva = valor(b.etPassNueva);
        String confirmar = valor(b.etPassConfirmar);

        b.tilPassActual.setError(null);
        b.tilPassNueva.setError(null);
        b.tilPassConfirmar.setError(null);

        if (actual.isEmpty()) {
            b.tilPassActual.setError("Ingresa tu contraseña actual");
            return;
        }
        String error = AuthValidator.validarPassword(nueva);
        if (error != null) {
            b.tilPassNueva.setError(error);
            return;
        }
        error = AuthValidator.validarConfirmacion(nueva, confirmar);
        if (error != null) {
            b.tilPassConfirmar.setError(error);
            return;
        }

        Context app = f.requireContext().getApplicationContext();
        new UsuarioRepositoryImpl(app).actualizarPerfil(
                new PerfilRequest(nombre, telefono, ciudad, email, fotoRemota, actual, nueva),
                new Callback<User>() {
                    @Override
                    public void onSuccess(User result) {
                        // La clave no se persiste: purga la de versiones previas.
                        SharedPreferences p = app.getSharedPreferences("pits360_prefs",
                                Context.MODE_PRIVATE);
                        p.edit().remove("remembered_password").apply();
                        if (f.isAdded()) limpiarPassword(b);
                        toast(f, "Contraseña actualizada");
                    }

                    @Override
                    public void onError(String message) {
                        toast(f, message);
                    }
                });
    }

    /** Cierra y vacia el formulario de clave. */
    public static void limpiarPassword(ViewPerfilAccionesBinding b) {
        mostrarPassword(b, false);
        b.etPassActual.setText("");
        b.etPassNueva.setText("");
        b.etPassConfirmar.setText("");
        b.tilPassActual.setError(null);
        b.tilPassNueva.setError(null);
        b.tilPassConfirmar.setError(null);
    }

    // Helpers ---------------------------------------------------------------

    private static String texto(EditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    /** Las claves se envian tal cual, sin recortar espacios. */
    private static String valor(EditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString();
    }

    private static void toast(Fragment f, String mensaje) {
        if (!f.isAdded()) return;
        Toast.makeText(f.requireContext(), mensaje, Toast.LENGTH_SHORT).show();
    }
}
