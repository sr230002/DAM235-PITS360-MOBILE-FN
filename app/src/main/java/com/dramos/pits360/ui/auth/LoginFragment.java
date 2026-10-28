package com.dramos.pits360.ui.auth;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AuthRepository;
import com.dramos.pits360.data.AuthRepositoryImpl;
import com.dramos.pits360.data.AuthValidator;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.auth.CredencialesStore;
import com.dramos.pits360.databinding.FragmentLoginBinding;
import com.dramos.pits360.model.User;
import com.google.android.material.snackbar.Snackbar;

public class LoginFragment extends Fragment {

    /** Error que el splash deja visible cuando el auto-login falla. */
    public static final String ARG_ERROR = "error";

    // Prefs compartidas con TokenStore/MainActivity.
    private static final String PREFS_NAME = "pits360_prefs";
    private static final String KEY_REMEMBERED_EMAIL = "remembered_email";
    // Legacy de versiones previas: solo se purga, nunca se vuelve a escribir.
    private static final String KEY_REMEMBERED_PASSWORD = "remembered_password";

    private FragmentLoginBinding binding;
    private AuthRepository authRepository;
    private CredencialesStore credenciales;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // getApplicationContext: el repo vive fuera del View, evita fuga de la Activity.
        authRepository = new AuthRepositoryImpl(requireContext().getApplicationContext());
        Context appContext = requireContext().getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        credenciales = new CredencialesStore(appContext);
        String remembered = prefs.getString(KEY_REMEMBERED_EMAIL, null);
        if (remembered != null && !remembered.isEmpty()) {
            binding.etEmail.setText(remembered);
            // La clave cifrada se prellena enmascarada: 1 toque tras logout o token caducado.
            String guardada = credenciales.passwordDe(remembered);
            if (guardada != null) {
                binding.etPassword.setText(guardada);
            }
            binding.switchRecordar.setChecked(true);
        }
        // Listener despues del prellenado: abrir la pantalla no guarda nada.
        binding.switchRecordar.setOnCheckedChangeListener((boton, marcado) -> recordarCambiado(marcado));
        binding.btnLogin.setOnClickListener(v -> doLogin());
        // No se hace auto-login aqui: el splash ya entra directo si hay sesion.
        // Si solo hay credenciales guardadas (token caducado), el splash reintenta solo
        // y, si fallan, cae aqui con los campos prellenados.
        String errorSplash = getArguments() != null ? getArguments().getString(ARG_ERROR) : null;
        if (errorSplash != null && !errorSplash.isEmpty()) {
            showError(errorSplash);
        }
        binding.linkRegistro.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.registroFragment);
        });
        binding.linkForgot.setOnClickListener(v -> pedirReset());
    }

    /** El backend no manda la clave: solo confirma el envio de instrucciones. */
    private void pedirReset() {
        EditText etCorreo = new EditText(requireContext());
        etCorreo.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etCorreo.setHint(R.string.login_email);
        etCorreo.setContentDescription(getString(R.string.login_email_desc));
        etCorreo.setAutofillHints(View.AUTOFILL_HINT_EMAIL_ADDRESS);
        etCorreo.setSingleLine(true);
        String actual = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        if (!actual.isEmpty()) {
            etCorreo.setText(actual);
            etCorreo.setSelection(actual.length());
        }
        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout contenedor = new FrameLayout(requireContext());
        contenedor.setPadding(margen, margen / 2, margen, 0);
        contenedor.addView(etCorreo,
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.login_forgot_title)
                .setView(contenedor)
                .setPositiveButton(R.string.login_forgot_cta, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        // Listener propio: el dialogo no se cierra si el correo es invalido o falla la red.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> enviarReset(etCorreo.getText().toString().trim(), dialog)));
        dialog.show();
    }

    private void enviarReset(String email, AlertDialog dialog) {
        if (binding == null) {
            return;
        }
        String error = AuthValidator.validarEmail(email);
        if (error != null) {
            Snackbar.make(binding.getRoot(), error, Snackbar.LENGTH_SHORT).show();
            return;
        }
        ocultarTeclado(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        binding.progressReset.setVisibility(View.VISIBLE);
        authRepository.recuperarPassword(email, new Callback<String>() {
            @Override
            public void onSuccess(String mensaje) {
                if (binding == null) {
                    return;
                }
                binding.progressReset.setVisibility(View.GONE);
                if (dialog.isShowing()) {
                    dialog.dismiss();
                }
                // Mensaje real del backend; el reset de clave lo hace admin.
                Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onError(String message) {
                if (binding == null) {
                    return;
                }
                // El dialogo queda abierto para reintentar con otro correo.
                binding.progressReset.setVisibility(View.GONE);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void ocultarTeclado(AlertDialog dialog) {
        View foco = dialog.getCurrentFocus();
        if (foco == null) {
            return;
        }
        InputMethodManager teclado = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (teclado != null) {
            teclado.hideSoftInputFromWindow(foco.getWindowToken(), 0);
        }
    }

    private void doLogin() {
        // El switch decide si la sesion sobrevive al cierre de la app.
        TokenStore tokenStore = new TokenStore(requireContext());
        tokenStore.setRemember(binding.switchRecordar.isChecked());
        String email = texto(binding.etEmail);
        String password = texto(binding.etPassword);
        binding.tvError.setVisibility(View.GONE);
        if (email.isEmpty()) {
            showError(getString(R.string.login_falta_email));
            return;
        }
        if (password.isEmpty()) {
            showError(getString(R.string.login_falta_password));
            return;
        }
        // Validación de formato: el error va en el campo que falla.
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        String emailError = AuthValidator.validarEmail(email);
        if (emailError != null) {
            binding.tilEmail.setError(emailError);
            return;
        }
        // La clave siempre la escribe el usuario: se valida su formato.
        String passwordError = AuthValidator.validarPassword(password);
        if (passwordError != null) {
            binding.tilPassword.setError(passwordError);
            return;
        }
        // Recordar usuario: guarda o borra el email en las prefs de la app.
        SharedPreferences prefs = requireContext().getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        if (binding.switchRecordar.isChecked()) {
            editor.putString(KEY_REMEMBERED_EMAIL, email);
        } else {
            editor.remove(KEY_REMEMBERED_EMAIL);
        }
        // Purga la clave que guardaban versiones previas en claro.
        editor.remove(KEY_REMEMBERED_PASSWORD);
        editor.apply();
        binding.btnLogin.setEnabled(false);
        CharSequence btnText = binding.btnLogin.getText();
        binding.btnLogin.setText("Conectando…");
        authRepository.login(email, password, new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                if (binding == null) return;
                // Login correcto: el logout deliberado ya no aplica y las credenciales
                // cifradas se guardan solo si el switch sigue marcado.
                tokenStore.limpiarLogoutExplicito();
                if (binding.switchRecordar.isChecked()) {
                    credenciales.guardar(email, password);
                } else {
                    credenciales.limpiar();
                }
                binding.btnLogin.setEnabled(true);
                binding.btnLogin.setText(btnText);
                Bundle args = new Bundle();
                args.putString("rol", user != null && user.rol != null ? user.rol : "cliente");
                Navigation.findNavController(binding.getRoot()).navigate(R.id.roleFragment, args);
            }

            @Override
            public void onError(String message) {
                if (binding == null) return;
                binding.btnLogin.setEnabled(true);
                binding.btnLogin.setText(btnText);
                showError(message);
            }
        });
    }

    /** Switch "Recordar usuario": ON recuerda email y clave cifrada; OFF borra todo. */
    private void recordarCambiado(boolean marcado) {
        if (binding == null) {
            return;
        }
        Context appContext = requireContext().getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        new TokenStore(appContext).setRemember(marcado);
        if (!marcado) {
            credenciales.limpiar();
            prefs.edit().remove(KEY_REMEMBERED_EMAIL).apply();
            return;
        }
        String email = texto(binding.etEmail);
        if (email.isEmpty()) {
            return;
        }
        prefs.edit().putString(KEY_REMEMBERED_EMAIL, email).apply();
        String password = texto(binding.etPassword);
        if (!password.isEmpty()) {
            credenciales.guardar(email, password);
        }
    }

    private String texto(EditText campo) {
        return campo.getText() != null ? campo.getText().toString().trim() : "";
    }

    private void showError(String message) {
        binding.tvError.setText(message);
        binding.tvError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
