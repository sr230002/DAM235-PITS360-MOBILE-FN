package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CatalogoPrecarga;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.databinding.FragmentDetalleOtAdminBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.OrdenEvento;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Tecnico;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.widget.Timeline;
import com.google.android.material.snackbar.Snackbar;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * D4-Detalle-OT-Admin. Pinta la orden real y cablea el workflow:
 * asignar tecnico (RECIBIDA), cobrar (TERMINADA), cerrar (PAGADA) y cancelar.
 */
public class DetalleOtAdminFragment extends Fragment {

    private static final String EST_RECIBIDA = "RECIBIDA";
    private static final String EST_ASIGNADA = "ASIGNADA";
    private static final String EST_EN_PROCESO = "EN_PROCESO";
    private static final String EST_TERMINADA = "TERMINADA";
    private static final String EST_PAGADA = "PAGADA";
    private static final String EST_FINALIZADA = "FINALIZADA";
    private static final String EST_CANCELADA = "CANCELADA";

    private FragmentDetalleOtAdminBinding binding;
    private OrdenRepository ordenRepository;
    private OrdenWorkflowRepository workflow;
    private Orden orden;
    private String ordenId;
    private UsuarioPublicoRepository usuarios;
    private List<Taller> talleres = new ArrayList<>();
    private List<Servicio> servicios = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetalleOtAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());
        ordenId = getArguments() != null ? getArguments().getString("ordenId") : null;

        // Bloques de blueprint sin dato real en la API.
        binding.cardFlujo.setVisibility(View.GONE);
        binding.cardRepuestos.setVisibility(View.GONE);
        binding.filaRepuestos.setVisibility(View.GONE);
        binding.filaMano.setVisibility(View.GONE);
        binding.tvIva.setVisibility(View.GONE);
        binding.btnLlamar.setVisibility(View.GONE);

        binding.tvReasignar.setOnClickListener(v -> mostrarDialogoTecnicos());
        binding.rowTecnico.setOnClickListener(v -> mostrarDialogoTecnicos());
        binding.ivTecnicoMenu.setOnClickListener(v -> mostrarDialogoTecnicos());
        binding.btnRegistrarPago.setOnClickListener(v -> accionPrincipal());
        binding.btnCancelar.setOnClickListener(v -> confirmarCancelacion());

        getParentFragmentManager().setFragmentResultListener(
                PagoSheetFragment.RESULT_KEY, this, (key, data) -> {
                    Snackbar.make(binding.getRoot(), getString(R.string.adm5_confirmado,
                            data.getString(PagoSheetFragment.ARG_METODO, ""),
                            data.getDouble(PagoSheetFragment.ARG_MONTO, 0.0)),
                            Snackbar.LENGTH_LONG).show();
                    recargar();
                });

        getParentFragmentManager().setFragmentResultListener(
                CancelarOtSheet.RESULT_KEY, this, (key, data) -> {
                    if (!isAdded()) return;
                    Snackbar.make(binding.getRoot(), R.string.cancelar_ot_exito,
                            Snackbar.LENGTH_SHORT).show();
                    recargar();
                });

        getParentFragmentManager().setFragmentResultListener(
                TecnicosSheetFragment.RESULT_KEY, this, (key, data) ->
                        asignar(new Tecnico(data.getString(TecnicosSheetFragment.RESULT_ID),
                                data.getString(TecnicosSheetFragment.RESULT_NOMBRE),
                                null, null, null)));

        CatalogoPrecarga.cargar(requireContext(), (talleres, servicios, vehiculos) -> {
            if (!isAdded()) return;
            this.talleres = talleres;
            this.servicios = servicios;
            this.vehiculos = vehiculos;
            recargar();
        });
    }

    private void recargar() {
        if (ordenId == null) {
            mostrarCargando(false);
            return;
        }
        if (orden == null) mostrarCargando(true);
        ordenRepository.getOrden(ordenId, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                orden = result;
                pintar();
                cargarEventos();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                mostrarCargando(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /** Skeleton de tarjeta en el primer load; los refrescos mantienen la orden pintada. */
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
                        orden != null ? orden.estado : null);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Timeline.mensaje(binding.containerTimeline, R.string.timeline_error);
            }
        });
    }

    private void pintar() {
        mostrarCargando(false);
        binding.topAppBar.setTitle(orden.numero != null ? orden.numero : getString(R.string.admin_detalle_title));

        Vehiculo vehiculo = vehiculo();
        if (vehiculo != null) {
            binding.tvVehiculo.setText(modelo(vehiculo));
            binding.tvPlaca.setText(texto(vehiculo.placa));
            binding.tvVehiculoMeta.setVisibility(View.VISIBLE);
            binding.tvVehiculoMeta.setText(getString(R.string.admin_detalle_km_fmt,
                    NumberFormat.getIntegerInstance(Locale.US).format(vehiculo.kilometraje)));
        } else {
            binding.tvVehiculo.setText("—");
            binding.tvPlaca.setText("—");
            binding.tvVehiculoMeta.setVisibility(View.GONE);
        }

        binding.tvClienteTipo.setVisibility(View.GONE);
        // No hay dato de bahia: el bloque no se inventa.
        binding.tvBahia.setVisibility(View.GONE);
        resolverCliente();

        Taller taller = taller();
        binding.tvTotalOt.setText(formatoTotal(orden.total));
        binding.tvOpEstado.setText(getString(R.string.admin_detalle_estado_fmt, texto(orden.estado)));
        binding.tvOpAvance.setText(getString(R.string.admin_detalle_avance_fmt,
                orden.avance != null ? orden.avance : 0));
        binding.pbAvance.setProgress(orden.avance != null ? orden.avance : 0, false);
        binding.pbAvance.setVisibility(View.VISIBLE);
        binding.tvOpServicio.setText(getString(R.string.admin_detalle_servicio_fmt, servicio()));
        binding.tvOpTaller.setText(getString(R.string.admin_detalle_taller_fmt,
                taller != null && taller.nombre != null ? taller.nombre : "—"));

        boolean asignado = orden.tecnicoId != null && !orden.tecnicoId.isEmpty();
        binding.tvTecnicoRol.setText(asignado
                ? R.string.admin_detalle_tecnico_asignado
                : R.string.admin_detalle_tecnico_sin_asignar);
        binding.tvTecnicoBadge.setVisibility(View.GONE);
        resolverTecnico();

        pintarAcciones();
    }

    /**
     * El id del tecnico no dice nada al admin: se resuelve el nombre con el perfil
     * publico. Si la llamada falla, se queda el id como identificador.
     */
    private void resolverTecnico() {
        String id = orden.tecnicoId;
        binding.tvTecnicoIni.setText("—");
        if (id == null || id.isEmpty()) {
            binding.tvTecnico.setText("—");
            return;
        }
        binding.tvTecnico.setText(id);
        usuarios.getUsuario(id, new Callback<User>() {
            @Override
            public void onSuccess(User result) {
                if (!isAdded() || binding == null || orden == null
                        || !id.equals(orden.tecnicoId)) {
                    return;
                }
                if (result.nombre != null && !result.nombre.trim().isEmpty()) {
                    binding.tvTecnico.setText(result.nombre);
                    binding.tvTecnicoIni.setText(iniciales(result.nombre));
                }
            }

            @Override
            public void onError(String message) {
                // Sin red se mantiene el id que ya esta pintado.
            }
        });
    }

    private Vehiculo vehiculo() {
        if (orden.vehiculo != null) return orden.vehiculo;
        for (Vehiculo vehiculo : vehiculos) {
            if (vehiculo.id != null && vehiculo.id.equals(orden.vehiculoId)) return vehiculo;
        }
        return null;
    }

    private Taller taller() {
        if (orden.taller != null) return orden.taller;
        for (Taller taller : talleres) {
            if (taller.id != null && taller.id.equals(orden.tallerId)) return taller;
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

    /** El cliente no viaja en la orden: se pide al perfil publico y se cachea en memoria. */
    private void resolverCliente() {
        String id = orden.usuarioId;
        if (id == null || id.isEmpty()) {
            pintarCliente(null, "—");
            return;
        }
        pintarCliente(null, id);
        usuarios.getUsuario(id, new Callback<User>() {
            @Override
            public void onSuccess(User result) {
                if (isAdded() && orden != null && id.equals(orden.usuarioId)) {
                    pintarCliente(result, id);
                }
            }

            @Override
            public void onError(String message) { }
        });
    }

    private void pintarCliente(User usuario, String id) {
        String nombre = usuario != null && usuario.nombre != null && !usuario.nombre.trim().isEmpty()
                ? usuario.nombre : id;
        binding.tvCliente.setText(nombre);
        binding.tvClienteIni.setText(usuario != null && usuario.nombre != null
                ? iniciales(usuario.nombre) : "—");
        binding.tvOpCliente.setText(getString(R.string.admin_detalle_cliente_fmt, nombre));
    }

    private void pintarAcciones() {
        String estado = orden.estado != null ? orden.estado : "";
        // El backend acepta reasignar hasta EN_PROCESO; TERMINADA+ responde 409.
        boolean asignable = EST_RECIBIDA.equals(estado) || EST_ASIGNADA.equals(estado)
                || EST_EN_PROCESO.equals(estado);
        int visibilidadAsignar = asignable ? View.VISIBLE : View.GONE;
        binding.tvReasignar.setVisibility(visibilidadAsignar);
        binding.ivTecnicoMenu.setVisibility(visibilidadAsignar);
        binding.tvReasignar.setText(orden.tecnicoId == null || orden.tecnicoId.isEmpty()
                ? R.string.admin_detalle_asignar_tecnico : R.string.adm4_tec_reasignar);

        boolean terminada = EST_TERMINADA.equals(estado);
        boolean pagada = EST_PAGADA.equals(estado);
        binding.btnRegistrarPago.setVisibility(terminada || pagada ? View.VISIBLE : View.GONE);
        binding.btnRegistrarPago.setEnabled(true);
        binding.btnRegistrarPago.setText(pagada
                ? R.string.admin_detalle_cerrar_orden : R.string.admin_detalle_registrar_pago);

        boolean cancelable = !pagada && !EST_FINALIZADA.equals(estado)
                && !EST_CANCELADA.equals(estado);
        binding.btnCancelar.setVisibility(cancelable ? View.VISIBLE : View.GONE);
    }

    private void accionPrincipal() {
        if (orden == null) return;
        if (EST_TERMINADA.equals(orden.estado)) {
            PagoSheetFragment.newInstance(orden.id, orden.total)
                    .show(getParentFragmentManager(), "pago_sheet");
        } else if (EST_PAGADA.equals(orden.estado)) {
            cerrar();
        }
    }

    private void cerrar() {
        binding.btnRegistrarPago.setEnabled(false);
        binding.btnRegistrarPago.setText(R.string.procesando);
        workflow.cerrar(orden.id, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                Snackbar.make(binding.getRoot(), R.string.admin_detalle_cerrar_orden,
                        Snackbar.LENGTH_SHORT).show();
                recargar();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    // Restaura el boton: la orden no cambio.
                    pintarAcciones();
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void confirmarCancelacion() {
        if (orden == null) return;
        // Un toque doble apilaria dos hojas con el mismo tag.
        if (getParentFragmentManager().findFragmentByTag("cancelar_sheet") != null) return;
        CancelarOtSheet.newInstance(orden.id, orden.numero)
                .show(getParentFragmentManager(), "cancelar_sheet");
    }

    private void mostrarDialogoTecnicos() {
        if (orden == null) return;
        // Estado cerrado: la fila avisa en vez de abrir un selector que el API rechazaria (409).
        if (!tecnicoEditable()) {
            Snackbar.make(binding.getRoot(), R.string.admin_detalle_tecnico_bloqueado,
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        // Un toque doble apilaría dos hojas con el mismo tag.
        if (getParentFragmentManager().findFragmentByTag("tecnicos_sheet") != null) return;
        TecnicosSheetFragment.newInstance(orden.tallerId, orden.tecnicoId)
                .show(getParentFragmentManager(), "tecnicos_sheet");
    }

    private boolean tecnicoEditable() {
        String estado = orden != null && orden.estado != null ? orden.estado : "";
        return EST_RECIBIDA.equals(estado) || EST_ASIGNADA.equals(estado)
                || EST_EN_PROCESO.equals(estado);
    }

    private void asignar(Tecnico tecnico) {
        workflow.asignarTecnico(orden.id, tecnico.id, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                Snackbar.make(binding.getRoot(), getString(
                        R.string.admin_detalle_tecnico_asignado_snackbar, tecnico.nombre),
                        Snackbar.LENGTH_SHORT).show();
                recargar();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private static String texto(String valor) {
        return valor != null && !valor.isEmpty() ? valor : "—";
    }

    private static String modelo(com.dramos.pits360.model.Vehiculo vehiculo) {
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

    private static String formatoTotal(double total) {
        return new DecimalFormat("$#,##0.00", new DecimalFormatSymbols(Locale.US)).format(total);
    }

    private static String iniciales(String valor) {
        if (valor == null || valor.trim().isEmpty()) return "—";
        String[] partes = valor.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length && i < 2; i++) {
            if (!partes[i].isEmpty()) {
                sb.append(Character.toUpperCase(partes[i].charAt(0)));
            }
        }
        return sb.length() > 0 ? sb.toString() : "—";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
