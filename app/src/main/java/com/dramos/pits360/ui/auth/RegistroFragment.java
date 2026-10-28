package com.dramos.pits360.ui.auth;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.AuthRepository;
import com.dramos.pits360.data.AuthRepositoryImpl;
import com.dramos.pits360.data.AuthValidator;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.UsuarioLocalRepository;
import com.dramos.pits360.data.UsuarioRepository;
import com.dramos.pits360.data.UsuarioRepositoryImpl;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.databinding.FragmentRegistroBinding;
import com.dramos.pits360.model.User;

import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegistroFragment extends Fragment {

    private static final String CATEGORIA_FOTO = "CLIENTE_PERFIL";

    private FragmentRegistroBinding binding;
    private AuthRepository authRepository;
    private UsuarioLocalRepository usuarioLocalRepository;
    private UsuarioRepository usuarioRepository;
    private AdjuntoRepository adjuntoRepository;
    private ExecutorService ioExecutor;

    /** Foto elegida en el registro: se sube al backend cuando la cuenta queda creada. */
    private Uri uriAvatar;

    private final ActivityResultLauncher<String> pickerFoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    uriAvatar = uri;
                    mostrarVistaPrevia(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegistroBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Blueprint A2-Registro: TopAppBar instOf Detalle=Atras (sin titulo, sin trail).
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        // getApplicationContext: el repo vive fuera del View, evita fuga de la Activity.
        Context app = requireContext().getApplicationContext();
        ioExecutor = Executors.newSingleThreadExecutor();
        authRepository = new AuthRepositoryImpl(app);
        usuarioLocalRepository = new UsuarioLocalRepository(app);
        usuarioRepository = new UsuarioRepositoryImpl(app);
        adjuntoRepository = new AdjuntoRepositoryImpl(app);
        binding.btnRegistro.setOnClickListener(v -> doRegistro());
        binding.btnFotoRegistro.setOnClickListener(v -> pickerFoto.launch("image/*"));
        binding.ivAvatarRegistro.setOnClickListener(v -> pickerFoto.launch("image/*"));
        binding.linkLogin.setOnClickListener(v -> {
            Navigation.findNavController(v).popBackStack();
        });
    }

    private void doRegistro() {
        String nombre = text(binding.etNombre);
        String email = text(binding.etEmail);
        String telefono = text(binding.etTelefono);
        // La contraseña no se recorta: el servidor guarda el texto exacto y LoginFragment tampoco lo recorta.
        String password = raw(binding.etPassword);
        String confirm = raw(binding.etConfirm);

        String error = AuthValidator.validarNombre(nombre);
        if (error == null) {
            error = AuthValidator.validarEmail(email);
        }
        if (error == null) {
            error = AuthValidator.validarPassword(password);
        }
        if (error == null) {
            error = AuthValidator.validarConfirmacion(password, confirm);
        }
        if (error != null) {
            showError(error);
            return;
        }
        if (!binding.cbTerms.isChecked()) {
            showError("Debes aceptar los términos");
            return;
        }

        binding.tvError.setVisibility(View.GONE);
        binding.btnRegistro.setEnabled(false);
        CharSequence btnText = binding.btnRegistro.getText();
        binding.btnRegistro.setText("Conectando…");
        authRepository.register(nombre, email, password, telefono, new Callback<User>() {
            @Override
            public void onSuccess(User user) {
                String rol = user != null && user.rol != null ? user.rol : "cliente";
                // Guarda la fila local antes de navegar: si la vista ya no existe, igual se persiste.
                usuarioLocalRepository.guardar(email, nombre, password, rol, telefono);
                if (binding == null) return;
                binding.btnRegistro.setEnabled(true);
                binding.btnRegistro.setText(btnText);
                Bundle args = new Bundle();
                args.putString("rol", rol);
                Navigation.findNavController(binding.getRoot()).navigate(R.id.roleFragment, args);
                // Avatar: se sube despues del alta; si falla, el registro sigue valido.
                subirAvatar(nombre, email, telefono);
            }

            @Override
            public void onError(String message) {
                if (binding == null) return;
                binding.btnRegistro.setEnabled(true);
                binding.btnRegistro.setText(btnText);
                showError(message);
            }
        });
    }

    /** Sube la foto como adjunto CLIENTE_PERFIL y la guarda en el perfil recien creado. */
    private void subirAvatar(String nombre, String email, String telefono) {
        if (uriAvatar == null) return;
        Uri uri = uriAvatar;
        adjuntoRepository.subirAdjunto(uri, CATEGORIA_FOTO, null, null, null, new Callback<AdjuntoDto>() {
            @Override
            public void onSuccess(AdjuntoDto result) {
                String url = result != null ? result.url : null;
                if (url == null || url.isEmpty()) return;
                usuarioRepository.actualizarPerfil(
                        new PerfilRequest(nombre, telefono.isEmpty() ? null : telefono, null, email, url, null, null),
                        new Callback<User>() {
                            @Override
                            public void onSuccess(User result) {
                                // La foto ya quedo en el perfil.
                            }

                            @Override
                            public void onError(String message) {
                                // El registro ya quedo: la foto se reintenta desde el perfil.
                            }
                        });
            }

            @Override
            public void onError(String message) {
                // Sin foto no se cae el registro: se reintenta desde el perfil.
            }
        });
    }

    /** Vista previa de la foto elegida (decodificada fuera del hilo principal). */
    private void mostrarVistaPrevia(Uri uri) {
        Context app = requireContext().getApplicationContext();
        ioExecutor.execute(() -> {
            Bitmap bmp = null;
            try (InputStream in = app.getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in);
            } catch (Exception ignored) {
                // No se pudo leer la imagen: se deja el avatar vacio.
            }
            final Bitmap resultado = bmp;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (binding != null && resultado != null) {
                    binding.ivAvatarRegistro.setImageTintList(null);
                    binding.ivAvatarRegistro.setImageBitmap(resultado);
                }
            });
        });
    }

    private String text(com.google.android.material.textfield.TextInputEditText input) {
        return input.getText() != null ? input.getText().toString().trim() : "";
    }

    private String raw(com.google.android.material.textfield.TextInputEditText input) {
        return input.getText() != null ? input.getText().toString() : "";
    }

    private void showError(String message) {
        binding.tvError.setText(message);
        binding.tvError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
            ioExecutor = null;
        }
    }
}
