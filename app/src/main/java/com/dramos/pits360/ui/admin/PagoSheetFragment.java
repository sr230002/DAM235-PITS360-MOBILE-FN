package com.dramos.pits360.ui.admin;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.databinding.FragmentPagoSheetBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.User;
import com.dramos.pits360.model.Vehiculo;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;
import java.util.Locale;

/**
 * D5-Pago-Manual-Sheet. Cobro real de una orden TERMINADA; cabecera desde la orden
 * y monto precargado con el total cuando existe.
 */
public class PagoSheetFragment extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "pago_confirmado";
    public static final String ARG_METODO = "metodo";
    public static final String ARG_MONTO = "monto";

    private static final String METODO_EFECTIVO = "EFECTIVO";
    private static final String METODO_TRANSFERENCIA = "TRANSFERENCIA";

    private FragmentPagoSheetBinding binding;
    private OrdenWorkflowRepository workflow;
    private OrdenRepository ordenRepository;
    private UsuarioPublicoRepository usuarios;
    private String ordenId;
    private double total = 0.0;
    private boolean efectivo = true;

    public static PagoSheetFragment newInstance(String ordenId, double total) {
        PagoSheetFragment fragment = new PagoSheetFragment();
        Bundle args = new Bundle();
        args.putString("ordenId", ordenId);
        args.putDouble("total", total);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPagoSheetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());

        if (getArguments() != null) {
            ordenId = getArguments().getString("ordenId");
            total = getArguments().getDouble("total", 0.0);
        }

        binding.tvTotal.setText(format(total));
        if (total > 0) {
            binding.etMonto.setText(String.format(Locale.US, "%.2f", total));
        }
        binding.etMonto.setSelectAllOnFocus(true);
        binding.etMonto.setOnFocusChangeListener((v, focused) -> {
            if (focused) binding.etMonto.selectAll();
        });

        // Distintivo "Total exacto": se muestra solo mientras el monto iguala el total OT.
        binding.etMonto.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tvTotalExacto.setVisibility(parse(s) == total ? View.VISIBLE : View.GONE);
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        binding.rbEfectivo.setOnClickListener(v -> seleccionarMetodo(true));
        binding.rbTransferencia.setOnClickListener(v -> seleccionarMetodo(false));
        seleccionarMetodo(true);

        binding.btnCerrar.setOnClickListener(v -> dismiss());
        binding.btnConfirmarPago.setOnClickListener(v -> confirmarPago());

        cargarOrden();
    }

    private void cargarOrden() {
        if (ordenId == null) return;
        ordenRepository.getOrden(ordenId, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                total = result.total > 0 ? result.total : total;
                binding.tvTotal.setText(format(total));
                binding.tvPagoNumero.setText(texto(result.numero));
                binding.tvPagoVehiculo.setText(vehiculo(result));
                resolverCliente(result.usuarioId);
            }

            @Override
            public void onError(String message) {
                // La hoja sigue usable con el total recibido por argumentos.
            }
        });
    }

    private void resolverCliente(String usuarioId) {
        if (usuarioId == null || usuarioId.isEmpty()) {
            binding.tvPagoCliente.setText("—");
            return;
        }
        binding.tvPagoCliente.setText(usuarioId);
        usuarios.getUsuario(usuarioId, new Callback<User>() {
            @Override
            public void onSuccess(User result) {
                if (isAdded() && result.nombre != null && !result.nombre.trim().isEmpty()) {
                    binding.tvPagoCliente.setText(result.nombre);
                }
            }

            @Override
            public void onError(String message) { }
        });
    }

    private String vehiculo(Orden orden) {
        if (orden.vehiculo == null) {
            if (orden.vehiculoId != null) cargarVehiculo(orden.vehiculoId);
            return "—";
        }
        return modelo(orden.vehiculo) + (orden.vehiculo.placa != null
                ? " · " + orden.vehiculo.placa : "");
    }

    private void cargarVehiculo(String vehiculoId) {
        new VehiculoRepositoryImpl(requireContext().getApplicationContext())
                .getVehiculos(new Callback<List<Vehiculo>>() {
                    @Override
                    public void onSuccess(List<Vehiculo> result) {
                        if (!isAdded()) return;
                        for (Vehiculo vehiculo : result) {
                            if (vehiculoId.equals(vehiculo.id)) {
                                binding.tvPagoVehiculo.setText(modelo(vehiculo)
                                        + (vehiculo.placa != null ? " · " + vehiculo.placa : ""));
                                return;
                            }
                        }
                    }

                    @Override
                    public void onError(String message) { }
                });
    }

    private void seleccionarMetodo(boolean esEfectivo) {
        efectivo = esEfectivo;
        binding.rbEfectivo.setBackgroundResource(
                esEfectivo ? R.drawable.bg_pay_metodo_on : R.drawable.bg_pay_metodo_off);
        binding.rbTransferencia.setBackgroundResource(
                esEfectivo ? R.drawable.bg_pay_metodo_off : R.drawable.bg_pay_metodo_on);
        binding.ivRadioEfectivo.setImageResource(
                esEfectivo ? R.drawable.ic_radio_pg_on : R.drawable.ic_radio_pg_off);
        binding.ivRadioTransferencia.setImageResource(
                esEfectivo ? R.drawable.ic_radio_pg_off : R.drawable.ic_radio_pg_on);
        binding.tilReferencia.setVisibility(esEfectivo ? View.GONE : View.VISIBLE);
    }

    private static String format(double monto) {
        return String.format(Locale.US, "$%.2f", monto);
    }

    private static String texto(String valor) {
        return valor != null && !valor.isEmpty() ? valor : "—";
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

    private static double parse(CharSequence s) {
        try {
            return Double.parseDouble(s.toString().trim());
        } catch (NumberFormatException e) {
            return -1.0;
        }
    }

    private void confirmarPago() {
        double monto = parse(binding.etMonto.getText());

        if (monto <= 0) {
            Snackbar.make(binding.getRoot(), R.string.pago_err_monto, Snackbar.LENGTH_SHORT).show();
            return;
        }

        String referencia = binding.etReferencia.getText() != null
                ? binding.etReferencia.getText().toString().trim() : null;
        if (!efectivo && (referencia == null || referencia.isEmpty())) {
            Snackbar.make(binding.getRoot(), R.string.pago_err_referencia,
                    Snackbar.LENGTH_SHORT).show();
            return;
        }

        final String metodo = efectivo ? METODO_EFECTIVO : METODO_TRANSFERENCIA;
        // Cobrar distinto del total es valido, pero no puede pasar en silencio.
        if (Math.abs(monto - total) > 0.005) {
            new AlertDialog.Builder(requireContext())
                    .setMessage(R.string.pago_monto_distinto)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.pago_continuar,
                            (dialog, which) -> enviarPago(monto, metodo, referencia))
                    .show();
            return;
        }
        enviarPago(monto, metodo, referencia);
    }

    private void enviarPago(double monto, String metodo, String referencia) {
        binding.btnConfirmarPago.setEnabled(false);
        binding.btnConfirmarPago.setText(R.string.procesando);
        workflow.pagar(ordenId, metodo, monto, efectivo ? null : referencia, new Callback<Orden>() {
            @Override
            public void onSuccess(Orden result) {
                if (!isAdded()) return;
                double montoReal = result.total > 0 ? result.total : monto;
                Bundle resultado = new Bundle();
                resultado.putString(ARG_METODO, metodo);
                resultado.putDouble(ARG_MONTO, montoReal);
                getParentFragmentManager().setFragmentResult(RESULT_KEY, resultado);
                dismiss();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnConfirmarPago.setEnabled(true);
                binding.btnConfirmarPago.setText(R.string.pago_confirmar);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
