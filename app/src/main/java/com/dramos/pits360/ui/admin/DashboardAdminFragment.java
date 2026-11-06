package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.databinding.FragmentDashboardAdminBinding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.User;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.admin.adapter.CitaAdminAdapter;
import com.dramos.pits360.ui.common.Cargando;
import com.google.android.material.snackbar.Snackbar;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/** D1-Dashboard-Admin: KPIs calculados desde citas y ordenes reales. */
public class DashboardAdminFragment extends Fragment {

    private static final String VACIO = "—";

    private FragmentDashboardAdminBinding binding;
    private CitaRepository citaRepository;
    private OrdenRepository ordenRepository;
    private UsuarioPublicoRepository usuarios;
    private CitaAdminAdapter adapter;
    private boolean cargado;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        citaRepository = new CitaRepositoryImpl(requireContext().getApplicationContext());
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());
        adapter = new CitaAdminAdapter();
        binding.recyclerCitas.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerCitas.setAdapter(adapter);

        binding.tvVerTodas.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_dashboardAdminFragment_to_solicitudesFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!cargado) mostrarCargando(true);
        cargarCitas();
        cargarOrdenes();
    }

    private void mostrarCargando(boolean cargando) {
        if (binding == null) return;
        if (cargando) {
            binding.boxContent.setVisibility(View.GONE);
            Cargando.tarjeta(binding.boxLoading);
        } else {
            cargado = true;
            Cargando.listo(binding.boxLoading);
            binding.boxContent.setVisibility(View.VISIBLE);
        }
    }

    private void cargarCitas() {
        final String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        citaRepository.getCitas(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> result) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                adapter.setCitas(result);
                int deHoy = 0;
                int convertidas = 0;
                for (Cita cita : result) {
                    if (!hoy.equals(cita.fecha)) continue;
                    deHoy++;
                    if ("CONVERTIDA".equals(cita.estado)) convertidas++;
                }
                binding.tvKpiCitasValor.setText(String.valueOf(deHoy));
                binding.tvKpiCitasSub.setText(
                        getString(R.string.admin_kpi_sub_convertidas, convertidas));
                binding.tvVerTodas.setText(
                        getString(R.string.adm_ver_todas_citas_fmt, result.size()));
                resolverClientes(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                adapter.setCitas(new ArrayList<>());
                binding.tvKpiCitasValor.setText(VACIO);
                binding.tvKpiCitasSub.setText("");
                binding.tvVerTodas.setText(getString(R.string.adm_ver_todas_citas_fmt, 0));
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /** La cita solo trae usuarioId: el nombre del cliente se pide al API. */
    private void resolverClientes(List<Cita> citas) {
        List<String> ids = new ArrayList<>();
        for (Cita cita : citas) {
            if (cita.usuarioId != null && !ids.contains(cita.usuarioId)) ids.add(cita.usuarioId);
        }
        if (ids.isEmpty()) return;

        final AtomicInteger pendientes = new AtomicInteger(ids.size());
        for (String id : ids) {
            usuarios.getUsuario(id, new Callback<User>() {
                @Override
                public void onSuccess(User user) {
                    if (user != null && user.nombre != null && !user.nombre.isEmpty()) {
                        for (Cita cita : citas) {
                            if (id.equals(cita.usuarioId)) cita.cliente = user.nombre;
                        }
                    }
                    listo(pendientes, citas);
                }

                @Override
                public void onError(String message) {
                    listo(pendientes, citas);
                }
            });
        }
    }

    /** Pinta al responder el ultimo usuario; las citas sin nombre caen al usuarioId. */
    private void listo(AtomicInteger pendientes, List<Cita> citas) {
        if (pendientes.decrementAndGet() != 0) return;
        if (!isAdded() || binding == null) return;
        adapter.setCitas(citas);
    }

    private void cargarOrdenes() {
        final String mes = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
        ordenRepository.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                int abiertas = 0;
                int enProceso = 0;
                int alertas = 0;
                int cobradasMes = 0;
                double ingresos = 0;
                for (Orden orden : result) {
                    String estado = orden.estado != null ? orden.estado : "";
                    if (!"FINALIZADA".equals(estado) && !"CANCELADA".equals(estado)) {
                        abiertas++;
                    }
                    if ("EN_PROCESO".equals(estado)) enProceso++;
                    if ("TERMINADA".equals(estado)) alertas++;
                    boolean cobrada = "PAGADA".equals(estado) || "FINALIZADA".equals(estado);
                    if (cobrada && orden.fecha != null && orden.fecha.startsWith(mes)) {
                        cobradasMes++;
                        ingresos += orden.total;
                    }
                }
                binding.tvKpiOtValor.setText(String.valueOf(abiertas));
                binding.tvKpiOtSub.setText(
                        getString(R.string.admin_kpi_sub_proceso, enProceso));
                binding.tvKpiAlertasValor.setText(String.valueOf(alertas));
                binding.tvKpiIngresosValor.setText(formatoIngresos(ingresos));
                binding.tvKpiIngresosSub.setText(
                        getString(R.string.admin_kpi_sub_ordenes, cobradasMes));
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                binding.tvKpiOtValor.setText(VACIO);
                binding.tvKpiOtSub.setText("");
                binding.tvKpiAlertasValor.setText(VACIO);
                binding.tvKpiIngresosValor.setText(VACIO);
                binding.tvKpiIngresosSub.setText("");
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private static String formatoIngresos(double total) {
        String patron = total == Math.rint(total) ? "$#,##0" : "$#,##0.00";
        return new DecimalFormat(patron, new DecimalFormatSymbols(Locale.US)).format(total);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
