package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.sync.SyncWorker;
import com.dramos.pits360.databinding.FragmentPerfilAdminBinding;
import com.dramos.pits360.ui.PerfilEditor;
import com.dramos.pits360.ui.PerfilFormularios;
import com.dramos.pits360.ui.Pits360Ui;

/**
 * Perfil del admin: mismos datos que su usuario (GET /me hidrata el TokenStore).
 * Solo se llega por el menu lateral, por eso no tiene tab en el bottom nav.
 */
public class PerfilAdminFragment extends Fragment {

    private FragmentPerfilAdminBinding binding;
    /** Telefono y ciudad editables en sitio: el TokenStore no los refresca el PUT. */
    private String telefono = "";
    private String ciudad = "";

    private final ActivityResultLauncher<String> pickerFoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    PerfilEditor.subirFoto(this, uri, this::pintarPerfil);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());

        TokenStore tokenStore = new TokenStore(requireContext());
        telefono = nz(tokenStore.getUserTelefono());
        ciudad = nz(tokenStore.getUserCiudad());

        binding.viewDatos.btnEditarDatos.setOnClickListener(v -> editarDatos(true));
        binding.viewDatos.btnCancelarDatos.setOnClickListener(v -> editarDatos(false));
        binding.viewDatos.btnGuardarDatos.setOnClickListener(v -> guardarDatos());
        binding.viewAcciones.btnCambiarPassword.setOnClickListener(v ->
                PerfilFormularios.mostrarPassword(binding.viewAcciones,
                        binding.viewAcciones.layoutPasswordEdit.getVisibility() != View.VISIBLE));
        binding.viewAcciones.btnPassCancelar.setOnClickListener(v ->
                PerfilFormularios.limpiarPassword(binding.viewAcciones));
        binding.viewAcciones.btnPassGuardar.setOnClickListener(v -> guardarPassword());
        binding.viewHeader.btnCambiarFotoPerfil.setOnClickListener(v -> pickerFoto.launch("image/*"));
        binding.viewAcciones.btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        pintarPerfil();
    }

    @Override
    public void onResume() {
        super.onResume();
        pintarPerfil();
    }

    private void pintarPerfil() {
        if (binding == null) return;
        TokenStore tokenStore = new TokenStore(requireContext());
        String nombre = nz(tokenStore.getUserNombre());
        if (nombre.isEmpty()) nombre = "Administrador Pits360";
        String email = nz(tokenStore.getUserEmail());
        binding.viewHeader.tvNombrePerfil.setText(nombre);
        binding.viewHeader.tvSubtituloPerfil.setText(email);

        PerfilFormularios.pintarDatos(binding.viewDatos, nombre, telefono, email, ciudad);

        PerfilEditor.pintarAvatar(binding.viewHeader.ivAvatar, binding.viewHeader.tvAvatarIniciales,
                tokenStore.getUserFotoUrl(), nombre);
    }

    // Datos y contrasena (mismo patron que el cliente) ----------------------

    private void editarDatos(boolean editar) {
        if (binding == null) return;
        TokenStore tokenStore = new TokenStore(requireContext());
        PerfilFormularios.editarDatos(binding.viewDatos, editar, nz(tokenStore.getUserNombre()),
                telefono, nz(tokenStore.getUserEmail()), ciudad);
    }

    private void guardarDatos() {
        if (binding == null) return;
        TokenStore tokenStore = new TokenStore(requireContext());
        PerfilFormularios.guardarDatos(this, binding.viewDatos, fotoRemota(tokenStore),
                (nombre, tel, ciu, email) -> {
                    telefono = tel;
                    ciudad = ciu;
                    pintarPerfil();
                });
    }

    private void guardarPassword() {
        if (binding == null) return;
        TokenStore tokenStore = new TokenStore(requireContext());
        PerfilFormularios.guardarPassword(this, binding.viewAcciones, nz(tokenStore.getUserNombre()),
                telefono, ciudad, nz(tokenStore.getUserEmail()), fotoRemota(tokenStore));
    }

    /** Solo la URL remota se manda al servidor: una ruta local no le sirve al backend. */
    private static String fotoRemota(TokenStore tokenStore) {
        String foto = tokenStore.getUserFotoUrl();
        return foto != null && foto.startsWith("http") ? foto : null;
    }

    private static String nz(String texto) {
        return texto != null ? texto : "";
    }

    private void cerrarSesion() {
        TokenStore tokenStore = new TokenStore(requireContext());
        // Logout deliberado: el splash no auto-loguea; login prellenado.
        tokenStore.marcarLogoutExplicito();
        tokenStore.clear();
        SyncWorker.cancel(requireContext());
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.splashFragment, true)
                .setLaunchSingleTop(true)
                .build();
        Navigation.findNavController(requireView()).navigate(R.id.loginFragment, null, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
