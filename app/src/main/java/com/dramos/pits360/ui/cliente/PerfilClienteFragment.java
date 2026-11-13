package com.dramos.pits360.ui.cliente;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.FotoLocalStore;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.UsuarioLocalRepository;
import com.dramos.pits360.data.UsuarioRepository;
import com.dramos.pits360.data.UsuarioRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.PerfilRequest;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.UserEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.databinding.FragmentPerfilClienteBinding;
import com.dramos.pits360.ui.PerfilFormularios;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.Vehiculo;

import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Perfil del cliente: datos editables en linea, avatar y cambio de clave aparte.
 * - Editar datos no pide contrasena: solo el cambio de clave la pide.
 * - La foto se copia a local (filesDir), se sube como adjunto CLIENTE_PERFIL y
 *   la URL remota se guarda en el perfil; sin red se queda la ruta local.
 */
public class PerfilClienteFragment extends Fragment {

    private static final String CATEGORIA_FOTO = "CLIENTE_PERFIL";
    /** Kilometraje desde el que se avisa del mantenimiento en la ficha del vehiculo. */
    private static final int KM_ALERTA_MANTENIMIENTO = 45000;

    private FragmentPerfilClienteBinding binding;
    private VehiculoRepository vehiculoRepository;
    private UsuarioRepository usuarioRepository;
    private AdjuntoRepository adjuntoRepository;
    private OrdenRepository ordenRepository;
    private UsuarioLocalRepository usuarioLocalRepository;
    private SyncRepository syncRepository;
    private TokenStore tokenStore;
    private ExecutorService ioExecutor;

    private volatile int pendientes = 0;
    private boolean autoSyncIntentado = false;
    private boolean sincronizando = false;
    private String textoSincronizar = "";

    /** URL remota de la foto o, sin red, la ruta local de la copia. */
    private String fotoUrl = "";
    private String telefono = "";
    private String ciudad = "";
    /** true = el formulario de edicion esta abierto. */
    private boolean editando = false;

    private final ActivityResultLauncher<String> pickerFoto =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    aplicarFotoElegida(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPerfilClienteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        com.dramos.pits360.ui.Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());
        Context app = requireContext().getApplicationContext();
        ioExecutor = Executors.newSingleThreadExecutor();
        vehiculoRepository = new VehiculoRepositoryImpl(app);
        usuarioRepository = new UsuarioRepositoryImpl(app);
        adjuntoRepository = new AdjuntoRepositoryImpl(app);
        ordenRepository = new OrdenRepositoryImpl(app);
        usuarioLocalRepository = new UsuarioLocalRepository(app);
        syncRepository = SyncRepository.getInstance(app);
        tokenStore = new TokenStore(app);
        autoSyncIntentado = false;
        sincronizando = false;
        textoSincronizar = binding.btnSincronizar.getText().toString();

        binding.viewDatos.btnEditarDatos.setOnClickListener(v -> editarDatos(!editando));
        binding.viewDatos.btnCancelarDatos.setOnClickListener(v -> editarDatos(false));
        binding.viewDatos.btnGuardarDatos.setOnClickListener(v -> guardarDatos());
        binding.viewAcciones.btnCambiarPassword.setOnClickListener(v ->
                PerfilFormularios.mostrarPassword(binding.viewAcciones,
                        binding.viewAcciones.layoutPasswordEdit.getVisibility() != View.VISIBLE));
        binding.viewAcciones.btnPassCancelar.setOnClickListener(v ->
                PerfilFormularios.limpiarPassword(binding.viewAcciones));
        binding.viewAcciones.btnPassGuardar.setOnClickListener(v -> guardarPassword());
        binding.viewHeader.btnCambiarFotoPerfil.setOnClickListener(v -> pickerFoto.launch("image/*"));
        binding.btnSincronizar.setOnClickListener(v -> sincronizar(true));
        binding.viewAcciones.btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        editarDatos(false);
        cargarPerfil();
        cargarVehiculos();
        cargarEstadisticas();
        actualizarPendientes();
    }

    @Override
    public void onResume() {
        super.onResume();
        actualizarPendientes();
        cargarPerfil();
    }

    // Perfil ---------------------------------------------------------------

    /** Nombre, correo y foto salen del TokenStore; telefono, ciudad y foto local de Room. */
    private void cargarPerfil() {
        if (binding == null) return;
        String guardada = tokenStore.getUserFotoUrl();
        if (guardada != null && !guardada.isEmpty()) {
            fotoUrl = guardada;
        }
        pintarCabecera();
        pintarDatos();

        final String email = emailActual();
        Context app = requireContext().getApplicationContext();
        ioExecutor.execute(() -> {
            UserEntity local = null;
            try {
                local = AppDatabase.getInstance(app).usuarioDao()
                        .getByEmail(UsuarioLocalRepository.normalizarEmail(email));
            } catch (Exception e) {
                // Sin fila local: se muestran los datos del TokenStore.
            }
            final String localTelefono = local != null && local.getTelefono() != null ? local.getTelefono() : "";
            final String localCiudad = local != null && local.getCiudad() != null ? local.getCiudad() : "";
            final String localFoto = local != null && local.getFotoUrl() != null ? local.getFotoUrl() : "";
            enHiloPrincipal(() -> {
                if (binding == null) return;
                if (!localTelefono.isEmpty()) telefono = localTelefono;
                if (!localCiudad.isEmpty()) ciudad = localCiudad;
                if (fotoUrl.isEmpty() && !localFoto.isEmpty()) fotoUrl = localFoto;
                pintarDatos();
                pintarAvatar();
            });
        });
    }

    private void pintarCabecera() {
        if (binding == null) return;
        binding.viewHeader.tvNombrePerfil.setText(nombreActual());
        binding.viewHeader.tvSubtituloPerfil.setText(emailActual());
    }

    private void pintarDatos() {
        if (binding == null) return;
        PerfilFormularios.pintarDatos(binding.viewDatos, nombreActual(), telefono,
                emailActual(), ciudad);
    }

    private String nombreActual() {
        String nombre = tokenStore.getUserNombre();
        return nombre != null ? nombre : "";
    }

    private String emailActual() {
        String email = tokenStore.getUserEmail();
        return email != null ? email : "";
    }

    // Edicion en linea -----------------------------------------------------

    /** Alterna entre la vista de datos y el formulario de edicion. */
    private void editarDatos(boolean editar) {
        if (binding == null) return;
        editando = editar;
        PerfilFormularios.editarDatos(binding.viewDatos, editar, nombreActual(), telefono,
                emailActual(), ciudad);
    }

    /** Guarda los datos con el formulario compartido; no pide contrasena. */
    private void guardarDatos() {
        if (binding == null) return;
        PerfilFormularios.guardarDatos(this, binding.viewDatos, fotoRemota(), this::datosGuardados);
    }

    private void datosGuardados(String nombre, String tel, String ciu, String email) {
        telefono = tel;
        ciudad = ciu;
        editando = false;
        if (binding == null) return;
        pintarCabecera();
        pintarDatos();
        pintarAvatar();
    }

    /** Formulario inline compartido: actual, nueva y confirmacion. */
    private void guardarPassword() {
        if (binding == null) return;
        PerfilFormularios.guardarPassword(this, binding.viewAcciones, nombreActual(), telefono,
                ciudad, emailActual(), fotoRemota());
    }

    /** Reintenta subir fotos que se guardaron solo localmente (sin red). */
    private void subirFotosPendientes() {
        Context app = requireContext().getApplicationContext();
        String usuarioId = tokenStore != null ? tokenStore.getUserId() : null;
        if (usuarioId == null) return;
        ioExecutor.execute(() -> {
            // Solo los vehiculos del usuario actual: la cache se comparte en el dispositivo.
            for (VehiculoEntity v : AppDatabase.getInstance(app).vehiculoDao()
                    .getAllByUsuario(usuarioId)) {
                if (v.fotoLocalPath == null || v.fotoLocalPath.isEmpty()) continue;
                if (v.fotoUrl != null && !v.fotoUrl.isEmpty()) continue;
                Uri uri = Uri.fromFile(new File(v.fotoLocalPath));
                final String vid = v.id;
                adjuntoRepository.subirAdjunto(uri, "CLIENTE_VEHICULO", vid, null, null,
                        new Callback<com.dramos.pits360.data.api.dto.AdjuntoDto>() {
                            @Override
                            public void onSuccess(com.dramos.pits360.data.api.dto.AdjuntoDto a) {
                                vehiculoRepository.actualizarFoto(vid, a.url, null,
                                        new Callback<Vehiculo>() {
                                            @Override public void onSuccess(Vehiculo x) { }
                                            @Override public void onError(String m) { }
                                        });
                            }

                            @Override
                            public void onError(String m) {
                                // Se reintenta en la proxima sincronizacion.
                            }
                        });
            }
        });
    }

    // Avatar ---------------------------------------------------------------
    /** Copia local de la foto elegida, la muestra y la sube si hay red. */
    private void aplicarFotoElegida(Uri uri) {
        Context app = requireContext().getApplicationContext();
        ioExecutor.execute(() -> {
            String ruta = null;
            Bitmap foto = null;
            try {
                ruta = FotoLocalStore.guardar(app, uri);
                if (ruta != null) {
                    foto = FotoLocalStore.leer(ruta);
                }
            } catch (Exception e) {
                // Sin copia local: se avisa y no se cambia la foto.
            }
            final String rutaFinal = ruta;
            final Bitmap bitmapFinal = foto;
            enHiloPrincipal(() -> {
                if (binding == null) return;
                if (rutaFinal == null) {
                    toast("No se pudo copiar la foto");
                    return;
                }
                aplicarAvatar(bitmapFinal, nombreActual());
                if (!syncRepository.isOnline()) {
                    // Sin red: se guarda solo la ruta local.
                    guardarFotoLocal(rutaFinal);
                    toast("Sin conexión: la foto se guardó localmente");
                    return;
                }
                subirFoto(rutaFinal, uri);
            });
        });
    }

    /** Sube el adjunto y guarda la URL remota en el perfil. */
    private void subirFoto(String rutaLocal, Uri uri) {
        adjuntoRepository.subirAdjunto(uri, CATEGORIA_FOTO, null, null, null, new Callback<AdjuntoDto>() {
            @Override
            public void onSuccess(AdjuntoDto result) {
                String url = result != null ? result.url : null;
                if (url == null || url.isEmpty()) {
                    guardarFotoLocal(rutaLocal);
                    toast("La foto se guardó localmente");
                    return;
                }
                guardarFotoRemota(url);
            }

            @Override
            public void onError(String message) {
                // La foto ya esta copiada en local: no se pierde.
                guardarFotoLocal(rutaLocal);
                toast("No se pudo subir la foto: " + message);
            }
        });
    }

    /** Envia la URL de la foto al perfil (PUT /api/perfil). */
    private void guardarFotoRemota(String url) {
        usuarioRepository.actualizarPerfil(
                new PerfilRequest(nombreActual(), telefono, ciudad, emailActual(), url, null, null),
                new Callback<User>() {
                    @Override
                    public void onSuccess(User result) {
                        if (binding == null) return;
                        fotoUrl = url;
                        pintarDatos();
                        pintarAvatar();
                        toast("Foto de perfil actualizada");
                    }

                    @Override
                    public void onError(String message) {
                        toast("No se pudo actualizar la foto: " + message);
                    }
                });
    }

    /** Solo la URL remota se manda al servidor: una ruta local no le sirve al backend. */
    private String fotoRemota() {
        return fotoUrl.startsWith("http") ? fotoUrl : null;
    }

    /** Sin red: la ruta local queda como foto del perfil (TokenStore + Room). */
    private void guardarFotoLocal(String ruta) {
        fotoUrl = ruta;
        tokenStore.saveProfile(tokenStore.getUserId(), nombreActual(), emailActual(),
                tokenStore.getUserRol(), ruta);
        usuarioLocalRepository.actualizarPerfil(emailActual(), nombreActual(), telefono, ciudad,
                ruta, null, tokenStore.getUserRol());
    }

    /** Pinta la foto: la remota se descarga, la local se lee del disco. */
    private void pintarAvatar() {
        if (binding == null) return;
        String foto = fotoUrl;
        if (foto.isEmpty()) {
            aplicarAvatar(null, nombreActual());
            return;
        }
        if (foto.startsWith("http")) {
            descargarAvatar(foto);
            return;
        }
        ioExecutor.execute(() -> {
            Bitmap bmp = null;
            try {
                bmp = FotoLocalStore.leer(foto);
            } catch (Exception e) {
                // Sin copia local: se muestran las iniciales.
            }
            final Bitmap resultado = bmp;
            enHiloPrincipal(() -> {
                if (binding == null) return;
                aplicarAvatar(resultado, nombreActual());
            });
        });
    }

    private void descargarAvatar(String url) {
        ioExecutor.execute(() -> {
            Bitmap bmp = null;
            try (InputStream in = URI.create(url).toURL().openStream()) {
                bmp = BitmapFactory.decodeStream(in);
            } catch (Exception e) {
                // Sin descarga: se muestran las iniciales.
            }
            final Bitmap resultado = bmp;
            enHiloPrincipal(() -> {
                if (binding == null) return;
                // Sin descarga: se muestran las iniciales.
                aplicarAvatar(resultado, nombreActual());
            });
        });
    }

    /** Con foto: la imagen manda y las iniciales se ocultan. Sin foto: solo iniciales. */
    private void aplicarAvatar(Bitmap foto, String nombre) {
        if (binding == null) return;
        if (foto != null) {
            binding.viewHeader.ivAvatar.setImageBitmap(foto);
            binding.viewHeader.tvAvatarIniciales.setVisibility(View.GONE);
            return;
        }
        binding.viewHeader.ivAvatar.setImageDrawable(null);
        binding.viewHeader.tvAvatarIniciales.setText(iniciales(nombre));
        binding.viewHeader.tvAvatarIniciales.setVisibility(View.VISIBLE);
    }

    /** Iniciales del nombre (texto sobre el avatar). */
    private String iniciales(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return "?";
        }
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) {
            String unico = partes[0];
            return unico.substring(0, Math.min(2, unico.length())).toUpperCase(Locale.ROOT);
        }
        return ("" + partes[0].charAt(0) + partes[partes.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    // Vehiculos ------------------------------------------------------------

    private void cargarVehiculos() {
        Callback<List<Vehiculo>> pintar = new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> result) {
                pintarVehiculos(result);
            }

            @Override
            public void onError(String message) {
                // Sin vehiculos: el contenedor queda vacio
            }
        };
        vehiculoRepository.getVehiculosDeCache(pintar);
        vehiculoRepository.getVehiculos(pintar);
    }

    private void pintarVehiculos(List<Vehiculo> result) {
        if (!isAdded() || binding == null) return;
        binding.tvVehiculosCont.setText(result.size() + " registrados");
        // El layout trae una fila semilla: se borra y se agrega la lista real.
        binding.containerVehiculos.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Vehiculo v : result) {
            View row = inflater.inflate(R.layout.item_vehiculo_row, binding.containerVehiculos, false);

            TextView tvNombre = row.findViewById(R.id.tv_vehiculo_nombre);
            TextView tvPlaca = row.findViewById(R.id.tv_vehiculo_placa);
            TextView tvEstado = row.findViewById(R.id.tv_vehiculo_estado);

            tvNombre.setText(v.marca + " " + v.modelo + " " + v.anio);
            tvPlaca.setText(v.placa);
            // Blueprint C10: la alerta de mantenimiento depende del kilometraje real.
            if (v.kilometraje >= KM_ALERTA_MANTENIMIENTO) {
                tvEstado.setText(R.string.perfil_veh_estado_alerta);
                tvEstado.setTextColor(requireContext().getColor(R.color.status_warning));
            } else {
                tvEstado.setText(R.string.perfil_veh_estado_ok);
                tvEstado.setTextColor(requireContext().getColor(R.color.status_success));
            }

            binding.containerVehiculos.addView(row);
        }
    }

    /** Visitas, puntos y garantias salen de las ordenes reales del cliente. */
    private void cargarEstadisticas() {
        Callback<List<Orden>> pintar = new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                pintarEstadisticas(result);
            }

            @Override
            public void onError(String message) {
                // Sin ordenes: los contadores se quedan como los pinta el layout.
            }
        };
        ordenRepository.getOrdenesDeCache(pintar);
        ordenRepository.getOrdenes(pintar);
    }

    private void pintarEstadisticas(List<Orden> result) {
        if (!isAdded() || binding == null) return;
        int garantias = 0;
        for (Orden o : result) {
            String estado = o.estado != null ? o.estado : "";
            if ("TERMINADA".equals(estado) || "PAGADA".equals(estado)
                    || "FINALIZADA".equals(estado) || "COMPLETADA".equals(estado)) {
                garantias++;
            }
        }
        binding.tvStatVisitasValor.setText(String.valueOf(result.size()));
        binding.tvStatPuntosValor.setText(
                String.format(Locale.US, "%,d", result.size() * 150));
        binding.tvStatGarantiasValor.setText(garantias + " Activas");
    }

    // Sincronizacion -------------------------------------------------------

    /**
     * Pendientes = vehiculos con estado_sincronizacion != SYNCED (VehiculoRepository) +
     * usuarios con pendiente_sincronizacion = 1 (Room). Consulta fuera del hilo principal.
     */
    private void actualizarPendientes() {
        if (ioExecutor == null) return;
        Context app = requireContext().getApplicationContext();
        try {
            ioExecutor.execute(() -> {
                int total = pendientes;
                try {
                    AppDatabase db = AppDatabase.getInstance(app);
                    total = vehiculoRepository.contarPendientes() + db.usuarioDao().countPendientes();
                } catch (Exception e) {
                    // conteo fallido: se conserva el ultimo valor conocido
                }
                int resultado = total;
                enHiloPrincipal(() -> {
                    if (binding == null) return;
                    pendientes = resultado;
                    binding.tvPendientes.setText("Pendientes: " + resultado);
                    // Auto-sync: al detectar pendientes se intenta subir sin esperar al boton.
                    if (resultado > 0) intentarAutoSync();
                });
            });
        } catch (Exception e) {
            // executor detenido: no hay nada que refrescar
        }
    }

    /** Auto-sync: una sola vez por visita, solo si hay red y hay pendientes. */
    private void intentarAutoSync() {
        if (autoSyncIntentado || sincronizando) return;
        if (!syncRepository.isOnline()) return;
        sincronizar(false);
    }

    private void sincronizar(boolean manual) {
        if (sincronizando || binding == null) return;
        if (!syncRepository.isOnline()) {
            if (manual) toast("Sin conexión: se sincronizará al recuperar la red");
            return;
        }
        // Reintenta subir fotos guardadas solo localmente.
        subirFotosPendientes();
        if (tokenStore.getToken() == null) {
            if (manual) toast("Sesión no válida: inicia sesión de nuevo");
            return;
        }
        sincronizando = true;
        autoSyncIntentado = true;
        binding.btnSincronizar.setEnabled(false);
        binding.btnSincronizar.setText("Sincronizando…");
        binding.progressSincronizar.setVisibility(View.VISIBLE);
        vehiculoRepository.subirPendientes(new Callback<Integer>() {
            @Override
            public void onSuccess(Integer result) {
                int subidos = result == null ? 0 : result;
                // Ademas de subir pendientes, refresca las tablas locales desde la API.
                syncRepository.syncAll();
                enHiloPrincipal(() -> {
                    terminarSincronizacion();
                    toast(subidos + " registros sincronizados");
                });
            }

            @Override
            public void onError(String message) {
                enHiloPrincipal(() -> {
                    terminarSincronizacion();
                    toast(message);
                });
            }
        });
    }

    private void terminarSincronizacion() {
        sincronizando = false;
        if (binding == null) return;
        binding.btnSincronizar.setEnabled(true);
        binding.btnSincronizar.setText(textoSincronizar);
        binding.progressSincronizar.setVisibility(View.GONE);
        actualizarPendientes();
    }

    // Sesion y utilidades -------------------------------------------------

    private void cerrarSesion() {
        TokenStore tokenStore = new TokenStore(requireContext());
        // Logout deliberado: el splash no auto-loguea; login prellenado.
        tokenStore.marcarLogoutExplicito();
        tokenStore.clear();
        com.dramos.pits360.data.sync.SyncWorker.cancel(requireContext());
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.splashFragment, true)
                .setLaunchSingleTop(true)
                .build();
        Navigation.findNavController(requireView()).navigate(R.id.loginFragment, null, options);
    }

    private void toast(String mensaje) {
        if (!isAdded()) return;
        Toast.makeText(requireContext(), mensaje, Toast.LENGTH_SHORT).show();
    }

    /** Los repositorios pueden responder en un hilo secundario: la UI exige el principal. */
    private void enHiloPrincipal(Runnable accion) {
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
