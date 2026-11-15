package com.dramos.pits360.ui.tecnico;

import android.content.Context;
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
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.data.sync.SyncWorker;
import com.dramos.pits360.databinding.FragmentTecnicoPerfilBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.ui.PerfilEditor;
import com.dramos.pits360.ui.PerfilFormularios;
import com.dramos.pits360.ui.Pits360Ui;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TecnicoPerfilFragment extends Fragment {

    private FragmentTecnicoPerfilBinding binding;
    private ExecutorService ioExecutor;
    /** Telefono y ciudad editables en sitio: el TokenStore no los refresca el PUT. */
    private String telefono = "";
    private String ciudad = "";

    private final ActivityResultLauncher<String> pickerFoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    PerfilEditor.subirFoto(this, uri, this::recargarPerfil);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTecnicoPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ioExecutor = Executors.newSingleThreadExecutor();
        TokenStore tokenStore = new TokenStore(requireContext());
        telefono = nz(tokenStore.getUserTelefono());
        ciudad = nz(tokenStore.getUserCiudad());

        Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());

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

        pintarPerfil(tokenStore);
        cargarTaller(tokenStore);
        cargarEstadisticas();

        binding.viewAcciones.btnCerrarSesion.setOnClickListener(v -> {
            // Logout deliberado: el splash no auto-loguea; login prellenado.
            tokenStore.marcarLogoutExplicito();
            tokenStore.clear();
            SyncWorker.cancel(requireContext());
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.splashFragment, true)
                    .setLaunchSingleTop(true)
                    .build();
            Navigation.findNavController(v).navigate(R.id.loginFragment, null, options);
        });
    }

    /** Nombre, iniciales, correo, rol y estado de red salen de TokenStore y de la red real. */
    private void pintarPerfil(TokenStore tokenStore) {
        if (binding == null) return;
        String nombre = nz(tokenStore.getUserNombre());
        if (nombre.isEmpty()) nombre = "Técnico Pits360";
        binding.topAppBar.setTitle(nombre);
        binding.viewHeader.tvNombrePerfil.setText(nombre);
        // Foto real o iniciales de respaldo.
        PerfilEditor.pintarAvatar(binding.viewHeader.ivAvatar, binding.viewHeader.tvAvatarIniciales,
                tokenStore.getUserFotoUrl(), nombre);

        String email = nz(tokenStore.getUserEmail());
        binding.topAppBar.setSubtitle(email.isEmpty() ? null : email);

        String rol = tokenStore.getUserRol();
        binding.viewHeader.tvSubtituloPerfil.setText(rol != null && !rol.isEmpty()
                ? capitalizar(rol) : getString(R.string.tecnico_perfil_especialidad));

        PerfilFormularios.pintarDatos(binding.viewDatos, nombre, telefono, email, ciudad);

        binding.tvOfflineSub.setText(SyncRepository.getInstance(requireContext()).isOnline()
                ? "Conectado · Sincronizado con servidor"
                : "Modo sin conexión · Datos locales SQLite");
    }

    /** Al volver de otro destino la foto o el nombre pueden haber cambiado. */
    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) pintarPerfil(new TokenStore(requireContext()));
    }

    /** Repinta tras editar datos, clave o foto. */
    private void recargarPerfil() {
        if (binding == null) return;
        pintarPerfil(new TokenStore(requireContext()));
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
                    pintarPerfil(new TokenStore(requireContext()));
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

    /** Nombre del taller asignado, leido de la cache local. Sin taller: queda el texto de respaldo. */
    private void cargarTaller(TokenStore tokenStore) {
        String tallerId = tokenStore.getTallerId();
        if (tallerId == null || tallerId.isEmpty() || ioExecutor == null) return;
        Context app = requireContext().getApplicationContext();
        ioExecutor.execute(() -> {
            TallerEntity taller = null;
            try {
                taller = AppDatabase.getInstance(app).tallerDao().getById(tallerId);
            } catch (Exception e) {
                // Sin cache de talleres: se conserva el texto de respaldo.
            }
            String nombre = taller != null ? taller.nombre : null;
            double rating = taller != null ? taller.rating : 0.0;
            if (nombre == null && rating <= 0) return;
            String turno = nombre != null ? nombre + " · Turno activo" : null;
            enHiloPrincipal(() -> {
                if (binding == null) return;
                if (turno != null) binding.tvTurnoVal.setText(turno);
                if (rating > 0) {
                    binding.tvStatRatingVal.setText(String.format(Locale.US, "%.1f", rating));
                }
            });
        });
    }

    /** Completadas y en taller: se cuentan las ordenes reales que devuelve el repositorio. */
    private void cargarEstadisticas() {
        new OrdenRepositoryImpl(requireContext().getApplicationContext())
                .getOrdenes(new Callback<List<Orden>>() {
                    @Override
                    public void onSuccess(List<Orden> result) {
                        if (binding == null) return;
                        int completadas = 0;
                        int enTaller = 0;
                        for (Orden orden : result) {
                            if (esCompletada(orden.estado)) completadas++;
                            else if (esEnTaller(orden.estado)) enTaller++;
                        }
                        binding.tvStatTotalVal.setText(String.valueOf(completadas));
                        binding.tvStatHoyVal.setText(String.valueOf(enTaller));
                    }

                    @Override
                    public void onError(String message) {
                        // Sin ordenes: se conservan los valores del layout.
                    }
                });
    }

    private static boolean esCompletada(String estado) {
        return "TERMINADA".equals(estado) || "PAGADA".equals(estado)
                || "FINALIZADA".equals(estado) || "COMPLETADA".equals(estado);
    }

    private static boolean esEnTaller(String estado) {
        return "RECIBIDA".equals(estado) || "ASIGNADA".equals(estado)
                || "DIAGNOSTICO".equals(estado) || "EN_PROCESO".equals(estado)
                || "ESPERANDO_REPUESTOS".equals(estado);
    }

    private static String capitalizar(String texto) {
        return texto.substring(0, 1).toUpperCase(Locale.ROOT) + texto.substring(1);
    }

    private static String nz(String texto) {
        return texto != null ? texto : "";
    }

    private static void enHiloPrincipal(Runnable accion) {
        new Handler(Looper.getMainLooper()).post(accion);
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
