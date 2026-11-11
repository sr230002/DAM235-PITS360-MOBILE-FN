package com.dramos.pits360.ui.cliente;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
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
import com.dramos.pits360.data.api.dto.OrdenAdjuntoDto;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.databinding.FragmentDetalleOtClienteBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.dramos.pits360.ui.widget.Timeline;
import com.google.android.material.snackbar.Snackbar;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** D9-Detalle-OT-Cliente: datos reales y timeline de orden_eventos. */
public class DetalleOtClienteFragment extends Fragment {

    private FragmentDetalleOtClienteBinding binding;
    private OrdenRepository ordenRepository;
    private OrdenWorkflowRepository workflow;
    private AdjuntoRepository adjuntos;
    private String ordenId;
    private Orden ordenActual;
    private UsuarioPublicoRepository usuarios;
    private List<Taller> talleres = new ArrayList<>();
    private List<Servicio> servicios = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetalleOtClienteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());
        adjuntos = new AdjuntoRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());
        ordenId = getArguments() != null ? getArguments().getString("ordenId") : null;

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        // El desglose del blueprint no existe en la API: solo el total real.
        binding.cardRepuestos.setVisibility(View.GONE);
        binding.filaRepuestos.setVisibility(View.GONE);
        binding.filaMano.setVisibility(View.GONE);
        binding.filaSubtotal.setVisibility(View.GONE);
        // No hay notas persistidas de la orden.
        binding.cardNotasTecnico.setVisibility(View.GONE);

        CatalogoPrecarga.cargar(requireContext(), (talleres, servicios, vehiculos) -> {
            if (!isAdded()) return;
            this.talleres = talleres;
            this.servicios = servicios;
            this.vehiculos = vehiculos;
            if (ordenActual != null) pintar(ordenActual);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        if (ordenId == null) {
            mostrarCargando(false);
            return;
        }
        if (ordenActual == null) mostrarCargando(true);
        ordenRepository.getOrden(ordenId, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                ordenActual = result;
                pintar(result);
                cargarEventos();
                cargarEvidencias();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    mostrarCargando(false);
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Skeleton de tarjeta en el primer load: despues la pantalla conserva lo pintado. */
    private void mostrarCargando(boolean cargando) {
        if (binding == null) return;
        if (cargando) {
            binding.boxContent.setVisibility(View.GONE);
            Cargando.tarjeta(binding.boxLoading);
        } else {
            Cargando.listo(binding.boxLoading);
            binding.boxContent.setVisibility(View.VISIBLE);
        }
    }

    private void cargarEventos() {
        workflow.eventos(ordenId, new Callback<List<OrdenEvento>>() {
            @Override
            public void onSuccess(List<OrdenEvento> result) {
                if (!isAdded()) return;
                Timeline.render(binding.containerTimeline, result,
                        ordenActual != null ? ordenActual.estado : null);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Timeline.mensaje(binding.containerTimeline, R.string.timeline_error);
            }
        });
    }

    /** Evidencias que subio el tecnico: miniaturas con su descripcion, tap = visor. */
    private void cargarEvidencias() {
        if (ordenId == null || binding == null) return;
        binding.cardEvidencias.setVisibility(View.VISIBLE);
        if (binding.containerEvidencias.getChildCount() == 0) {
            binding.progressEvidencias.setVisibility(View.VISIBLE);
        }
        adjuntos.getAdjuntosOrden(ordenId, new Callback<List<OrdenAdjuntoDto>>() {
            @Override
            public void onSuccess(List<OrdenAdjuntoDto> result) {
                if (!isAdded() || binding == null) return;
                pintarEvidencias(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.progressEvidencias.setVisibility(View.GONE);
                // Sin red y sin miniaturas previas: la card no aporta nada.
                binding.cardEvidencias.setVisibility(
                        binding.containerEvidencias.getChildCount() > 0 ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void pintarEvidencias(List<OrdenAdjuntoDto> filas) {
        binding.progressEvidencias.setVisibility(View.GONE);
        binding.containerEvidencias.removeAllViews();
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
                iv.setContentDescription(getString(R.string.detalle_ot_evidencia_foto_desc));
                final String url = fila.adjunto.url;
                ImagenRemota.cargar(iv, CloudinaryUrls.paraLista(url), R.drawable.img_fallback);
                iv.setOnClickListener(v -> verEvidencia(url));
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

                binding.containerEvidencias.addView(col);
                total++;
            }
        }
        binding.cardEvidencias.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
    }

    /** Visor simple: imagen grande en un dialogo con boton de cierre. */
    private void verEvidencia(String url) {
        if (!isAdded()) return;
        ImageView imagen = new ImageView(requireContext());
        imagen.setAdjustViewBounds(true);
        imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagen.setContentDescription(getString(R.string.detalle_ot_evidencia_foto_desc));
        ImagenRemota.cargar(imagen, CloudinaryUrls.paraDetalle(url), R.drawable.img_fallback);
        new AlertDialog.Builder(requireContext())
                .setView(imagen)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    private void pintar(Orden orden) {        mostrarCargando(false);
        String estado = orden.estado != null ? orden.estado : "";
        binding.tvNumero.setText(orden.numero != null ? orden.numero : "—");
        binding.tvEstado.setText(estado.isEmpty() ? "—" : estado);
        binding.tvEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                requireContext(), getEstadoBg(estado)));
        binding.tvEstado.setTextColor(ContextCompat.getColor(
                requireContext(), getEstadoTextColor(estado)));
        binding.tvFecha.setText(orden.fecha != null ? orden.fecha : "—");
        binding.tvTotal.setText(new DecimalFormat("$#,##0.00",
                new DecimalFormatSymbols(Locale.US)).format(orden.total));

        if (orden.metodoPago != null && !orden.metodoPago.isEmpty()) {
            binding.tvMetodoPago.setVisibility(View.VISIBLE);
            binding.tvMetodoPago.setText(getString(R.string.detalle_ot_pago_fmt, orden.metodoPago));
        } else {
            binding.tvMetodoPago.setVisibility(View.GONE);
        }

        Vehiculo vehiculo = vehiculo(orden);
        if (vehiculo != null) {
            binding.tvVehiculo.setText(modelo(vehiculo));
            binding.tvPlaca.setText(vehiculo.placa != null ? vehiculo.placa : "—");
        } else {
            binding.tvVehiculo.setText("—");
            binding.tvPlaca.setText("—");
        }
        Taller taller = taller(orden);
        if (taller != null) {
            binding.tvTaller.setText(taller.nombre != null ? taller.nombre : "—");
            binding.tvTallerDireccion.setText(taller.direccion != null
                    ? taller.direccion : "—");
        } else {
            binding.tvTaller.setText("—");
            binding.tvTallerDireccion.setText("—");
        }
        resolverTecnico(orden.tecnicoId);
    }

    private Vehiculo vehiculo(Orden orden) {
        if (orden.vehiculo != null) return orden.vehiculo;
        for (Vehiculo vehiculo : vehiculos) {
            if (vehiculo.id != null && vehiculo.id.equals(orden.vehiculoId)) return vehiculo;
        }
        return null;
    }

    private Taller taller(Orden orden) {
        if (orden.taller != null) return orden.taller;
        for (Taller taller : talleres) {
            if (taller.id != null && taller.id.equals(orden.tallerId)) return taller;
        }
        return null;
    }

    /** El nombre del tecnico no viaja en la orden: se pide al perfil publico. */
    private void resolverTecnico(String tecnicoId) {
        if (tecnicoId == null || tecnicoId.isEmpty()) {
            binding.cardTecnico.setVisibility(View.GONE);
            return;
        }
        binding.cardTecnico.setVisibility(View.VISIBLE);
        binding.tvTecnicoNombre.setText(tecnicoId);
        usuarios.getUsuario(tecnicoId, new Callback<User>() {
            @Override
            public void onSuccess(User result) {
                if (isAdded()) pintarTecnico(result, tecnicoId);
            }

            @Override
            public void onError(String message) {
                if (isAdded()) binding.cardTecnico.setVisibility(View.GONE);
            }
        });
    }

    private void pintarTecnico(User usuario, String id) {
        binding.tvTecnicoNombre.setText(usuario != null && usuario.nombre != null
                && !usuario.nombre.trim().isEmpty() ? usuario.nombre : id);
    }

    private static String modelo(Vehiculo vehiculo) {
        StringBuilder sb = new StringBuilder();
        if (vehiculo.marca != null) sb.append(vehiculo.marca);
        if (vehiculo.modelo != null) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(vehiculo.modelo);
        }
        if (vehiculo.anio > 0) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(vehiculo.anio);
        }
        return sb.length() > 0 ? sb.toString() : "—";
    }

    private static int getEstadoBg(String estado) {
        if ("TERMINADA".equals(estado) || "PAGADA".equals(estado) || "FINALIZADA".equals(estado)) {
            return R.color.status_success_bg;
        }
        if ("CANCELADA".equals(estado)) return R.color.status_danger_bg;
        if ("EN_PROCESO".equals(estado)) return R.color.status_info_bg;
        return R.color.status_warning_bg;
    }

    private static int getEstadoTextColor(String estado) {
        if ("TERMINADA".equals(estado) || "PAGADA".equals(estado) || "FINALIZADA".equals(estado)) {
            return R.color.status_success;
        }
        if ("CANCELADA".equals(estado)) return R.color.status_danger;
        if ("EN_PROCESO".equals(estado)) return R.color.status_info;
        return R.color.status_warning;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
