package com.dramos.pits360.ui.tecnico;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CatalogoPrecarga;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.api.dto.OrdenAdjuntoDto;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.data.util.ImageOptimizer;
import com.dramos.pits360.databinding.FragmentTecnicoDetalleOtBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.dramos.pits360.ui.widget.Timeline;
import com.google.android.material.snackbar.Snackbar;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Detalle de OT del tecnico: inicia (ASIGNADA) y termina (EN_PROCESO) con nota opcional. */
public class TecnicoDetalleOtFragment extends Fragment {

    private static final String CATEGORIA_EVIDENCIA = "ORDEN_EVIDENCIA";

    private FragmentTecnicoDetalleOtBinding binding;
    private OrdenRepository ordenRepository;
    private OrdenWorkflowRepository workflow;
    private AdjuntoRepository adjuntos;
    private Orden orden;
    private String ordenId;
    private Context appContext;
    private UsuarioPublicoRepository usuarios;
    private List<Servicio> servicios = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();
    private final ExecutorService fotoExecutor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    // Picker de imagen (galeria/camara del sistema): sin permisos de almacenamiento.
    private final ActivityResultLauncher<String> evidenciaLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(),
                    this::pedirComentarioEvidencia);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTecnicoDetalleOtBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        appContext = requireContext().getApplicationContext();
        ordenRepository = new OrdenRepositoryImpl(appContext);
        workflow = new OrdenWorkflowRepositoryImpl(appContext);
        adjuntos = new AdjuntoRepositoryImpl(appContext);
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());
        ordenId = getArguments() != null ? getArguments().getString("ordenId") : null;

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        binding.btnAgregarRepuesto.setVisibility(View.GONE);
        // Bloques del blueprint sin dato real: rampa, flujo, repuestos y prioridad.
        binding.cardFlujoTecnico.setVisibility(View.GONE);
        binding.cardRepuestosTecnico.setVisibility(View.GONE);
        binding.cardRampa.setVisibility(View.GONE);
        binding.tvPrioridad.setVisibility(View.GONE);
        binding.notaPrevia.setVisibility(View.GONE);
        binding.btnGuardarNota.setOnClickListener(v -> guardarNota());
        binding.btnSubirEvidencia.setOnClickListener(v -> {
            if (esEditable()) evidenciaLauncher.launch("image/*");
        });
        binding.btnReportarAvance.setOnClickListener(v -> {
            if (orden == null) return;
            if ("ASIGNADA".equals(orden.estado)) {
                avanzar("EN_PROCESO");
            } else if ("EN_PROCESO".equals(orden.estado)) {
                avanzar("TERMINADA");
            }
        });

        CatalogoPrecarga.cargar(requireContext(), (talleres, servicios, vehiculos) -> {
            if (!isAdded()) return;
            this.servicios = servicios;
            this.vehiculos = vehiculos;
            if (orden != null) pintar();
        });

        cargar();
    }

    private void cargar() {
        if (ordenId == null) return;
        ordenRepository.getOrden(ordenId, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                orden = result;
                pintar();
                cargarEventos();
                cargarEvidencia();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void cargarEventos() {
        workflow.eventos(ordenId, new Callback<List<OrdenEvento>>() {
            @Override
            public void onSuccess(List<OrdenEvento> result) {
                if (!isAdded()) return;
                Timeline.render(binding.containerEventos, result,
                        orden != null ? orden.estado : null);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Timeline.mensaje(binding.containerEventos, R.string.timeline_error);
            }
        });
    }

    private void pintar() {
        binding.topAppBar.setTitle(orden.numero != null ? orden.numero : getString(R.string.tecnico_detalle_title));
        Vehiculo vehiculo = vehiculo();
        if (vehiculo != null) {
            binding.tvVehiculo.setText(vehiculo.marca + " " + vehiculo.modelo + " "
                    + vehiculo.anio);
            binding.tvPlaca.setText(vehiculo.placa != null ? vehiculo.placa : "—");
        } else {
            binding.tvVehiculo.setText("—");
            binding.tvPlaca.setText("—");
        }
        binding.tvServicio.setText(servicio());
        resolverCliente(orden.usuarioId);

        int avance = orden.avance != null ? orden.avance : 0;
        binding.tvProgreso.setText(getString(R.string.ordenes_avance_pct, avance));

        boolean asignada = "ASIGNADA".equals(orden.estado);
        boolean enProceso = "EN_PROCESO".equals(orden.estado);
        binding.btnReportarAvance.setEnabled(true);
        binding.btnReportarAvance.setVisibility(asignada || enProceso
                ? View.VISIBLE : View.GONE);
        binding.btnReportarAvance.setText(asignada
                ? R.string.tecnico_detalle_iniciar : R.string.tecnico_detalle_terminar);

        // Nota y evidencia: solo con la OT abierta; cerrada = solo lectura.
        boolean editable = asignada || enProceso;
        boolean cerrada = "TERMINADA".equals(orden.estado) || "PAGADA".equals(orden.estado)
                || "FINALIZADA".equals(orden.estado) || "CANCELADA".equals(orden.estado);
        binding.btnGuardarNota.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.etNota.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.cardEvidencia.setVisibility(editable ? View.VISIBLE : View.GONE);
        binding.tvSoloLectura.setVisibility(cerrada ? View.VISIBLE : View.GONE);
    }

    private boolean esEditable() {
        return orden != null
                && ("ASIGNADA".equals(orden.estado) || "EN_PROCESO".equals(orden.estado));
    }

    private Vehiculo vehiculo() {
        if (orden.vehiculo != null) return orden.vehiculo;
        for (Vehiculo vehiculo : vehiculos) {
            if (vehiculo.id != null && vehiculo.id.equals(orden.vehiculoId)) return vehiculo;
        }
        return null;
    }

    private String servicio() {
        if (orden.trabajos != null && !orden.trabajos.isEmpty()) return orden.trabajos;
        for (Servicio servicio : servicios) {
            if (servicio.id != null && servicio.id.equals(orden.servicioId)) {
                return servicio.nombre != null ? servicio.nombre : "—";
            }
        }
        return "—";
    }

    private void resolverCliente(String usuarioId) {
        if (usuarioId == null || usuarioId.isEmpty()) {
            binding.tvCliente.setText("—");
            return;
        }
        binding.tvCliente.setText(usuarioId);
        usuarios.getUsuario(usuarioId, new Callback<User>() {
            @Override
            public void onSuccess(User result) {
                if (isAdded() && result.nombre != null && !result.nombre.trim().isEmpty()) {
                    binding.tvCliente.setText(result.nombre);
                }
            }

            @Override
            public void onError(String message) { }
        });
    }

    private void avanzar(String estado) {
        if (orden == null) return;
        String nota = binding.etNota.getText() != null
                ? binding.etNota.getText().toString().trim() : "";
        binding.btnReportarAvance.setEnabled(false);
        workflow.avanzar(orden.id, estado, nota.isEmpty() ? null : nota, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                binding.etNota.setText("");
                Snackbar.make(binding.getRoot(), estado, Snackbar.LENGTH_SHORT).show();
                cargar();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnReportarAvance.setEnabled(true);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    // Nota explicita ------------------------------------------------------

    private void guardarNota() {
        if (!esEditable()) return;
        String texto = binding.etNota.getText() != null
                ? binding.etNota.getText().toString().trim() : "";
        if (texto.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.tecnico_nota_vacia, Snackbar.LENGTH_SHORT).show();
            return;
        }
        final String ordenActual = orden.id;
        binding.btnGuardarNota.setEnabled(false);
        binding.btnGuardarNota.setText(R.string.tecnico_guardando);
        workflow.nota(ordenActual, texto, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                binding.btnGuardarNota.setEnabled(true);
                binding.btnGuardarNota.setText(R.string.tecnico_detalle_guardar_nota);
                binding.etNota.setText("");
                Snackbar.make(binding.getRoot(), R.string.tecnico_nota_guardada,
                        Snackbar.LENGTH_SHORT).show();
                cargar();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnGuardarNota.setEnabled(true);
                binding.btnGuardarNota.setText(R.string.tecnico_detalle_guardar_nota);
                // 409 = la OT ya no admite escritura: recargar deja el gating correcto.
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                cargar();
            }
        });
    }

    // Evidencia -----------------------------------------------------------

    private void cargarEvidencia() {
        if (ordenId == null) return;
        adjuntos.getAdjuntosOrden(ordenId, new Callback<List<OrdenAdjuntoDto>>() {
            @Override
            public void onSuccess(List<OrdenAdjuntoDto> result) {
                if (!isAdded() || binding == null) return;
                pintarEvidencia(result);
            }

            @Override
            public void onError(String message) {
                // Sin red: se conservan las miniaturas que ya estaban pintadas.
            }
        });
    }

    private void pintarEvidencia(List<OrdenAdjuntoDto> filas) {
        binding.containerEvidencia.removeAllViews();
        int total = 0;
        if (filas != null) {
            for (OrdenAdjuntoDto fila : filas) {
                if (fila == null || fila.adjunto == null
                        || fila.adjunto.url == null || fila.adjunto.url.isEmpty()) continue;
                LinearLayout col = new LinearLayout(requireContext());
                col.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(94), dp(100));
                lp.setMarginEnd(dp(8));
                col.setLayoutParams(lp);

                ImageView iv = new ImageView(requireContext());
                iv.setLayoutParams(new LinearLayout.LayoutParams(dp(94), dp(70)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackgroundResource(R.drawable.bg_ficha_tecnico);
                iv.setContentDescription(getString(R.string.tecnico_detalle_evidencia_foto_desc));
                ImagenRemota.cargar(iv, CloudinaryUrls.paraLista(fila.adjunto.url),
                        R.drawable.img_fallback);
                col.addView(iv);

                String descripcion = fila.descripcion != null
                        ? fila.descripcion : fila.adjunto.descripcion;
                if (descripcion != null && !descripcion.trim().isEmpty()) {
                    TextView caption = new TextView(requireContext());
                    caption.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT));
                    caption.setText(descripcion.trim());
                    caption.setTextSize(9);
                    caption.setMaxLines(2);
                    caption.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    caption.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
                    col.addView(caption);
                }

                binding.containerEvidencia.addView(col);
                total++;
            }
        }
        binding.scrollEvidencia.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
        binding.tvEvidenciaPill.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
        binding.tvEvidenciaPill.setText(total > 1
                ? getString(R.string.tecnico_detalle_evidencia_pill_n, total)
                : getString(R.string.tecnico_detalle_evidencia_pill));
    }

    private void pedirComentarioEvidencia(Uri uri) {
        if (uri == null || !esEditable()) return;
        EditText et = new EditText(requireContext());
        et.setHint(R.string.tecnico_evidencia_desc_hint);
        et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(150)});
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.tecnico_evidencia_desc_tit)
                .setView(et)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.tecnico_evidencia_subir, (d, w) -> {
                    String descripcion = et.getText() != null
                            ? et.getText().toString().trim() : "";
                    subirEvidencia(uri, descripcion.isEmpty() ? null : descripcion);
                })
                .show();
    }

    private void subirEvidencia(Uri uri, String descripcion) {
        if (uri == null || !esEditable()) return;
        final String ordenActual = orden.id;
        if (fotoExecutor.isShutdown()) return;
        binding.btnSubirEvidencia.setEnabled(false);
        binding.progressEvidencia.setVisibility(View.VISIBLE);
        fotoExecutor.execute(() -> {
            File jpeg = ImageOptimizer.aJpeg(appContext, uri);
            if (jpeg == null) {
                post(() -> {
                    if (!isAdded() || binding == null) return;
                    binding.btnSubirEvidencia.setEnabled(true);
                    binding.progressEvidencia.setVisibility(View.GONE);
                    snackbar(getString(R.string.tecnico_evidencia_error));
                });
                return;
            }
            adjuntos.subirAdjunto(Uri.fromFile(jpeg), CATEGORIA_EVIDENCIA, null, ordenActual,
                    descripcion, new Callback<AdjuntoDto>() {
                        @Override
                        public void onSuccess(AdjuntoDto result) {
                            // El jpeg temporal ya viajo: se libera el cache.
                            jpeg.delete();
                            post(() -> {
                                if (!isAdded() || binding == null) return;
                                binding.btnSubirEvidencia.setEnabled(true);
                                binding.progressEvidencia.setVisibility(View.GONE);
                                snackbar(getString(R.string.tecnico_evidencia_subida));
                                cargarEvidencia();
                            });
                        }

                        @Override
                        public void onError(String message) {
                            jpeg.delete();
                            post(() -> {
                                if (!isAdded() || binding == null) return;
                                binding.btnSubirEvidencia.setEnabled(true);
                                binding.progressEvidencia.setVisibility(View.GONE);
                                snackbar(message);
                                cargarEvidencia();
                            });
                        }
                    });
        });
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private void snackbar(String mensaje) {
        if (!isAdded()) return;
        Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_LONG).show();
    }

    private void post(Runnable r) {
        main.post(r);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        fotoExecutor.shutdown();
    }
}
