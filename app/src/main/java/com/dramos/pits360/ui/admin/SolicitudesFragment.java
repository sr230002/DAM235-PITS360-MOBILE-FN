package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.util.Timestamps;
import com.dramos.pits360.databinding.FragmentSolicitudesBinding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.User;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import retrofit2.Call;
import retrofit2.Response;

public class SolicitudesFragment extends Fragment {

    private FragmentSolicitudesBinding binding;
    private SolicitudAdapter adapter;
    private CitaRepositoryImpl citaRepository;
    private OrdenWorkflowRepository workflow;
    private VehiculoRepository vehiculoRepository;
    private ServicioRepository servicioRepository;
    private TallerRepository tallerRepository;

    private final List<Solicitud> allSolicitudes = new ArrayList<>();
    /** Cita esperando que el selector de tecnicos devuelva el elegido. */
    private Solicitud pendienteConvertir;
    /** Cache de perfiles por sesion: volver al tab no repite un GET por cita. */
    private static final Map<String, User> USUARIOS = new HashMap<>();
    private String filtroActual = "Pendiente";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSolicitudesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        citaRepository = new CitaRepositoryImpl(requireContext().getApplicationContext());
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());
        vehiculoRepository = new VehiculoRepositoryImpl(requireContext().getApplicationContext());
        servicioRepository = new ServicioRepositoryImpl(requireContext().getApplicationContext());
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());

        adapter = new SolicitudAdapter(new ArrayList<>(), new SolicitudAdapter.OnSolicitudActionListener() {
            @Override
            public void onAprobar(Solicitud s) {
                aprobar(s);
            }

            @Override
            public void onRechazar(Solicitud s) {
                rechazar(s);
            }

            @Override
            public void onConvertir(Solicitud s) {
                convertir(s);
            }
        });

        binding.recyclerSolicitudes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerSolicitudes.setAdapter(adapter);

        getParentFragmentManager().setFragmentResultListener(ListaSelectSheet.RESULT_KEY,
                getViewLifecycleOwner(), (key, resultado) -> {
                    Solicitud pendiente = pendienteConvertir;
                    pendienteConvertir = null;
                    String tecnicoId = resultado.getString(ListaSelectSheet.RESULT_ID);
                    if (pendiente != null && tecnicoId != null) convertir(pendiente, tecnicoId);
                });

        binding.chipPendientes.setOnClickListener(v -> {
            filtroActual = "Pendiente";
            filtrar(filtroActual);
        });
        binding.chipAprobadas.setOnClickListener(v -> {
            filtroActual = "Aprobada";
            filtrar(filtroActual);
        });
        binding.chipRechazadas.setOnClickListener(v -> {
            filtroActual = "Rechazada";
            filtrar(filtroActual);
        });

        pintarFiltros();
        if (allSolicitudes.isEmpty()) Cargando.lista(binding.boxLoading);
        pintarCache();
        cargar();
    }

    /** Chip activo = pill de acento; inactivos = pill base. */
    private void pintarFiltros() {
        pintarFiltro(binding.chipPendientes, "Pendiente".equals(filtroActual));
        pintarFiltro(binding.chipAprobadas, "Aprobada".equals(filtroActual));
        pintarFiltro(binding.chipRechazadas, "Rechazada".equals(filtroActual));
    }

    private void pintarFiltro(TextView chip, boolean activo) {
        if (activo) {
            chip.setBackgroundResource(R.drawable.bg_filtro_chip_on);
            chip.setBackgroundTintList(null);
            chip.setTextColor(ContextCompat.getColor(chip.getContext(), R.color.text_on_action));
        } else {
            chip.setBackgroundResource(R.drawable.bg_filtro);
            chip.setBackgroundTintList(ContextCompat.getColorStateList(
                    chip.getContext(), R.color.bg_surface));
            chip.setTextColor(ContextCompat.getColor(chip.getContext(), R.color.text_secondary));
        }
    }

    /** Room primero: el tab pinta al instante y la red refresca detras. */
    private void pintarCache() {
        citaRepository.getCitasDeCache(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                if (isAdded() && binding != null && !result.isEmpty()) pintar(result);
            }

            @Override
            public void onError(String message) { }
        });
    }

    /**
     * Antes de pedir las citas se calientan las caches de vehiculo/servicio/taller:
     * la cita solo guarda ids y el adapter necesita los nombres.
     */
    private void cargar() {
        final AtomicInteger pendientes = new AtomicInteger(3);
        vehiculoRepository.getVehiculos(new Callback<List<com.dramos.pits360.model.Vehiculo>>() {
            @Override
            public void onSuccess(List<com.dramos.pits360.model.Vehiculo> result) {
                listo(pendientes);
            }

            @Override
            public void onError(String message) {
                listo(pendientes);
            }
        });
        servicioRepository.getServicios(new Callback<List<com.dramos.pits360.model.Servicio>>() {
            @Override
            public void onSuccess(List<com.dramos.pits360.model.Servicio> result) {
                listo(pendientes);
            }

            @Override
            public void onError(String message) {
                listo(pendientes);
            }
        });
        tallerRepository.getTalleres(new Callback<List<com.dramos.pits360.model.Taller>>() {
            @Override
            public void onSuccess(List<com.dramos.pits360.model.Taller> result) {
                listo(pendientes);
            }

            @Override
            public void onError(String message) {
                listo(pendientes);
            }
        });
    }

    private void listo(AtomicInteger pendientes) {
        if (pendientes.decrementAndGet() == 0) cargarCitas();
    }

    private void cargarCitas() {
        if (!isAdded()) return;
        citaRepository.getCitas(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                if (!isAdded()) return;
                resolverUsuarios(result, () -> {
                    if (!isAdded() || binding == null) return;
                    pintar(result);
                });
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Cargando.listo(binding.boxLoading);
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void pintar(List<Cita> citas) {
        allSolicitudes.clear();
        // Admin scoped: una cache vieja puede traer citas de otro taller (403 al aprobar).
        String propio = TalleresVisibles.propio(requireContext());
        for (Cita c : citas) {
            if (propio != null && c.taller != null && !propio.equals(c.taller.id)) continue;
            allSolicitudes.add(mapCita(c));
        }
        actualizarContadores();
        Cargando.listo(binding.boxLoading);
        filtrar(filtroActual);
    }

    /** El nombre/telefono del cliente no esta en Room: se pide al API por usuarioId. */
    private void resolverUsuarios(List<Cita> citas, Runnable done) {
        List<String> ids = new ArrayList<>();
        for (Cita cita : citas) {
            if (cita.usuarioId != null && !USUARIOS.containsKey(cita.usuarioId)
                    && !ids.contains(cita.usuarioId)) {
                ids.add(cita.usuarioId);
            }
        }
        if (ids.isEmpty()) {
            done.run();
            return;
        }
        final AtomicInteger pendientes = new AtomicInteger(ids.size());
        Pits360Api api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();
        for (String id : ids) {
            api.getUsuario(id).enqueue(new retrofit2.Callback<ApiResponse<User>>() {
                @Override
                public void onResponse(Call<ApiResponse<User>> call, Response<ApiResponse<User>> response) {
                    ApiResponse<User> envelope = response.body();
                    if (response.isSuccessful() && envelope != null && envelope.data != null) {
                        USUARIOS.put(id, envelope.data);
                    }
                    avanzar(pendientes, done);
                }

                @Override
                public void onFailure(Call<ApiResponse<User>> call, Throwable t) {
                    avanzar(pendientes, done);
                }
            });
        }
    }

    private void avanzar(AtomicInteger pendientes, Runnable done) {
        if (pendientes.decrementAndGet() == 0) done.run();
    }

    private Solicitud mapCita(Cita c) {
        String vehiculo;
        String placa;
        if (c.vehiculo != null) {
            vehiculo = (c.vehiculo.marca != null ? c.vehiculo.marca : "") + " " +
                    (c.vehiculo.modelo != null ? c.vehiculo.modelo : "");
            vehiculo = vehiculo.trim();
            if (vehiculo.isEmpty()) vehiculo = "—";
            placa = c.vehiculo.placa != null ? c.vehiculo.placa : "—";
        } else {
            vehiculo = "—";
            placa = "—";
        }
        User usuario = c.usuarioId != null ? USUARIOS.get(c.usuarioId) : null;
        String nombre = usuario != null && texto(usuario.nombre)
                ? usuario.nombre : (texto(c.cliente) ? c.cliente : "—");
        String telefono = usuario != null && texto(usuario.telefono)
                ? usuario.telefono : "—";
        String servicio = texto(c.servicio) ? c.servicio : "—";
        String precio = c.precio > 0 ? String.format(Locale.US, "$%.2f", c.precio) : "—";
        String fecha = c.fecha != null ? c.fecha : "—";
        String hora = c.hora != null ? c.hora : "—";
        return new Solicitud(c.id, nombre, telefono, vehiculo, placa, servicio, precio,
                fecha, hora, mapEstado(c.estado), c.estado,
                c.taller != null ? c.taller.id : null, c.clienteFotoUrl);
    }

    private static boolean texto(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }

    private static String mapEstado(String estado) {
        if ("PROGRAMADA".equals(estado)) return "Pendiente";
        if ("CONFIRMADA".equals(estado)) return "Aprobada";
        if ("CANCELADA".equals(estado)) return "Rechazada";
        if ("CONVERTIDA".equals(estado)) return "Aprobada";
        return estado != null ? estado : "Pendiente";
    }

    private void actualizarContadores() {
        int pend = 0, apr = 0, rec = 0;
        for (Solicitud s : allSolicitudes) {
            if ("Pendiente".equals(s.estado)) pend++;
            else if ("Aprobada".equals(s.estado)) apr++;
            else if ("Rechazada".equals(s.estado)) rec++;
        }
        binding.chipPendientes.setText("Pendientes (" + pend + ")");
        binding.chipAprobadas.setText("Aprobadas (" + apr + ")");
        binding.chipRechazadas.setText("Rechazadas (" + rec + ")");
        binding.tvAviso.setText(getResources().getQuantityString(
                R.plurals.solicitudes_aviso, pend, pend));
        binding.avisoSolicitudes.setVisibility(pend > 0 ? View.VISIBLE : View.GONE);
    }

    private void filtrar(String estado) {
        List<Solicitud> filtradas = new ArrayList<>();
        for (Solicitud s : allSolicitudes) {
            if (s.estado.equals(estado)) {
                filtradas.add(s);
            }
        }
        adapter.setSolicitudes(filtradas);
        pintarFiltros();
        boolean vacio = filtradas.isEmpty();
        binding.recyclerSolicitudes.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.tvEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
    }

    private void aprobar(Solicitud s) {
        procesar(s.id);
        Pits360Api api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();
        api.aprobarCita(s.id).enqueue(new retrofit2.Callback<ApiResponse<CitaEntity>>() {
            @Override
            public void onResponse(Call<ApiResponse<CitaEntity>> call, Response<ApiResponse<CitaEntity>> response) {
                terminarProcesando();
                if (!isAdded()) return;
                if (response.code() == 403) {
                    sinPermiso();
                    return;
                }
                if (response.isSuccessful()) {
                    Snackbar.make(binding.getRoot(), "Solicitud aprobada", Snackbar.LENGTH_SHORT).show();
                    recargarCitas(false);
                } else {
                    String msg = (response.body() != null && response.body().message != null)
                            ? response.body().message : "Error: " + response.code();
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<CitaEntity>> call, Throwable t) {
                terminarProcesando();
                if (isAdded()) {
                    Snackbar.make(binding.getRoot(), "Error de red: " + t.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void rechazar(Solicitud s) {
        procesar(s.id);
        Pits360Api api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();
        api.rechazarCita(s.id).enqueue(new retrofit2.Callback<ApiResponse<CitaEntity>>() {
            @Override
            public void onResponse(Call<ApiResponse<CitaEntity>> call, Response<ApiResponse<CitaEntity>> response) {
                terminarProcesando();
                if (!isAdded()) return;
                if (response.code() == 403) {
                    sinPermiso();
                    return;
                }
                if (response.isSuccessful()) {
                    Snackbar.make(binding.getRoot(), "Solicitud rechazada", Snackbar.LENGTH_SHORT).show();
                    recargarCitas(false);
                } else {
                    String msg = (response.body() != null && response.body().message != null)
                            ? response.body().message : "Error: " + response.code();
                    Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<CitaEntity>> call, Throwable t) {
                terminarProcesando();
                if (isAdded()) {
                    Snackbar.make(binding.getRoot(), "Error de red: " + t.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void convertir(Solicitud s) {
        workflow.tecnicos(s.tallerId, new Callback<List<com.dramos.pits360.model.Tecnico>>() {
            @Override
            public void onSuccess(List<com.dramos.pits360.model.Tecnico> result) {
                if (!isAdded() || binding == null) return;
                List<ListaSelectSheet.Item> items = new ArrayList<>();
                for (com.dramos.pits360.model.Tecnico tecnico : result) {
                    items.add(new ListaSelectSheet.Item(tecnico.id, tecnico.nombre, tecnico.email));
                }
                if (items.isEmpty()) {
                    Snackbar.make(binding.getRoot(), R.string.solicitud_sin_tecnicos,
                            Snackbar.LENGTH_LONG).show();
                    return;
                }
                pendienteConvertir = s;
                ListaSelectSheet.newInstance(
                        getString(R.string.admin_detalle_seleccionar_tecnico), s.servicio, null, items)
                        .show(getParentFragmentManager(), "tecnico_convertir");
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Tecnico elegido: la API crea la OT ya asignada. */
    private void convertir(Solicitud s, String tecnicoId) {
        procesar(s.id);
        workflow.convertirCita(s.id, tecnicoId, new Callback<com.dramos.pits360.model.Orden>() {
            @Override
            public void onSuccess(com.dramos.pits360.model.Orden result) {
                terminarProcesando();
                if (!isAdded()) return;
                Snackbar.make(binding.getRoot(),
                        getString(R.string.solicitud_convertida, result.numero),
                        Snackbar.LENGTH_LONG).show();
                recargarCitas(true);
            }

            @Override
            public void onError(String message) {
                terminarProcesando();
                if (!isAdded()) return;
                // shortcut: el workflow solo expone texto, el 403 se detecta en el mensaje.
                if (message != null && message.contains("403")) {
                    sinPermiso();
                    return;
                }
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /** Cita cacheada de otro taller: el backend ya no autoriza la accion. */
    private void sinPermiso() {
        if (!isAdded() || binding == null) return;
        Snackbar.make(binding.getRoot(), R.string.adm_solicitud_sin_permiso,
                Snackbar.LENGTH_LONG).show();
        recargarCitas(false);
    }

    /** Bloquea las acciones de esa fila y avisa; el adapter apaga sus botones. */
    private void procesar(String id) {
        if (adapter == null || binding == null) return;
        adapter.setProcesando(id);
        Snackbar.make(binding.getRoot(), R.string.solicitud_procesando, Snackbar.LENGTH_SHORT).show();
    }

    private void terminarProcesando() {
        if (adapter != null) adapter.setProcesando(null);
    }

    /**
     * Tras aprobar/rechazar/convertir la cache queda vieja y la lista se
     * repinta al momento: sin esto la fila seguia en su estado hasta cambiar de tab.
     */
    private void recargarCitas(boolean convertir) {
        if (!isAdded()) return;
        android.content.Context app = requireContext().getApplicationContext();
        Timestamps.invalidar(app, Timestamps.CITAS);
        if (convertir) Timestamps.invalidar(app, Timestamps.ORDENES);
        cargarCitas();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // Modelo interno para solicitudes
    static class Solicitud {
        String id;
        String nombre;
        String telefono;
        String vehiculo;
        String placa;
        String servicio;
        String precio;
        String fecha;
        String hora;
        String estado;
        String estadoApi;
        /** Taller de la cita: acota el selector de tecnicos al convertir. */
        String tallerId;
        /** Foto del cliente (null = avatar con iniciales). */
        String fotoUrl;

        Solicitud(String id, String nombre, String telefono, String vehiculo, String placa,
                  String servicio, String precio, String fecha, String hora, String estado,
                  String estadoApi, String tallerId, String fotoUrl) {
            this.id = id;
            this.nombre = nombre;
            this.telefono = telefono;
            this.vehiculo = vehiculo;
            this.placa = placa;
            this.servicio = servicio;
            this.precio = precio;
            this.fecha = fecha;
            this.hora = hora;
            this.estado = estado;
            this.estadoApi = estadoApi;
            this.tallerId = tallerId;
            this.fotoUrl = fotoUrl;
        }
    }

    // Adapter interno
    static class SolicitudAdapter extends RecyclerView.Adapter<SolicitudAdapter.SolicitudViewHolder> {

        interface OnSolicitudActionListener {
            void onAprobar(Solicitud s);
            void onRechazar(Solicitud s);
            void onConvertir(Solicitud s);
        }

        private List<Solicitud> solicitudes = new ArrayList<>();
        private OnSolicitudActionListener listener;
        /** Fila con una accion en vuelo: sus botones quedan apagados. */
        private String procesandoId;

        SolicitudAdapter(List<Solicitud> solicitudes, OnSolicitudActionListener listener) {
            this.solicitudes = new ArrayList<>(solicitudes);
            this.listener = listener;
        }

        void setSolicitudes(List<Solicitud> solicitudes) {
            this.solicitudes = new ArrayList<>(solicitudes);
            notifyDataSetChanged();
        }

        void setProcesando(String id) {
            procesandoId = id;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public SolicitudViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_solicitud, parent, false);
            return new SolicitudViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull SolicitudViewHolder holder, int position) {
            Solicitud s = solicitudes.get(position);
            holder.tvNombre.setText(s.nombre);
            holder.tvTelefono.setText(s.telefono);
            holder.tvVehiculo.setText(s.vehiculo);
            holder.tvPlaca.setText(s.placa);
            holder.tvServicio.setText(s.servicio);
            holder.tvPrecio.setText(s.precio);
            holder.tvFecha.setText(s.fecha);
            holder.tvHora.setText(s.hora);
            holder.tvEstado.setText(s.estado);

            // Avatar con iniciales
            String iniciales = s.nombre.length() > 1 && !"—".equals(s.nombre)
                    ? s.nombre.substring(0, 2).toUpperCase()
                    : (s.nombre.length() > 0 ? s.nombre.substring(0, 1).toUpperCase() : "—");
            ImagenRemota.cargarAvatar(holder.ivAvatar, s.fotoUrl, holder.tvAvatar, iniciales);

            // Color del estado
            int bgColor;
            int textColor;
            if ("Aprobada".equals(s.estado)) {
                bgColor = R.color.status_success_bg;
                textColor = R.color.status_success;
            } else if ("Rechazada".equals(s.estado)) {
                bgColor = R.color.status_danger_bg;
                textColor = R.color.status_danger;
            } else {
                bgColor = R.color.bg_surface;
                textColor = R.color.text_avatar;
            }
            holder.tvEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                    holder.itemView.getContext(), bgColor));
            holder.tvEstado.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), textColor));

            holder.btnAprobar.setOnClickListener(v -> {
                if (listener != null) listener.onAprobar(s);
            });
            holder.btnRechazar.setOnClickListener(v -> {
                if (listener != null) listener.onRechazar(s);
            });

            boolean programada = "PROGRAMADA".equals(s.estadoApi);
            // CONFIRMADA solo ofrece convertir: aprobar/rechazar ya no aplican (daban 409).
            boolean convertible = "CONFIRMADA".equals(s.estadoApi);
            holder.btnAprobar.setVisibility(programada ? View.VISIBLE : View.GONE);
            holder.btnRechazar.setVisibility(programada ? View.VISIBLE : View.GONE);
            holder.btnConvertir.setVisibility(convertible ? View.VISIBLE : View.GONE);
            holder.boxAcciones.setVisibility(programada ? View.VISIBLE : View.GONE);
            holder.btnConvertir.setOnClickListener(v -> {
                if (listener != null) listener.onConvertir(s);
            });

            boolean ocupada = s.id != null && s.id.equals(procesandoId);
            holder.btnAprobar.setEnabled(!ocupada);
            holder.btnRechazar.setEnabled(!ocupada);
            holder.btnConvertir.setEnabled(!ocupada);
        }

        @Override
        public int getItemCount() {
            return solicitudes.size();
        }

        static class SolicitudViewHolder extends RecyclerView.ViewHolder {
            final android.widget.ImageView ivAvatar;
            final TextView tvAvatar;
            final TextView tvNombre;
            final TextView tvTelefono;
            final TextView tvEstado;
            final TextView tvVehiculo;
            final TextView tvPlaca;
            final TextView tvServicio;
            final TextView tvPrecio;
            final TextView tvFecha;
            final TextView tvHora;
            final View boxAcciones;
            final com.google.android.material.button.MaterialButton btnAprobar;
            final com.google.android.material.button.MaterialButton btnRechazar;
            final com.google.android.material.button.MaterialButton btnConvertir;

            SolicitudViewHolder(@NonNull View itemView) {
                super(itemView);
                tvAvatar = itemView.findViewById(R.id.tv_avatar);
                ivAvatar = itemView.findViewById(R.id.iv_avatar);
                tvNombre = itemView.findViewById(R.id.tv_nombre);
                tvTelefono = itemView.findViewById(R.id.tv_telefono);
                tvEstado = itemView.findViewById(R.id.tv_estado);
                tvVehiculo = itemView.findViewById(R.id.tv_vehiculo);
                tvPlaca = itemView.findViewById(R.id.tv_placa);
                tvServicio = itemView.findViewById(R.id.tv_servicio);
                tvPrecio = itemView.findViewById(R.id.tv_precio);
                tvFecha = itemView.findViewById(R.id.tv_fecha);
                tvHora = itemView.findViewById(R.id.tv_hora);
                btnAprobar = itemView.findViewById(R.id.btn_aprobar);
                btnRechazar = itemView.findViewById(R.id.btn_rechazar);
                btnConvertir = itemView.findViewById(R.id.btn_convertir);
                boxAcciones = itemView.findViewById(R.id.box_acciones);
            }
        }
    }
}