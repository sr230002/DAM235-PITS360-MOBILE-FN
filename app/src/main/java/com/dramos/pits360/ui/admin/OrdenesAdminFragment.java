package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CatalogoPrecarga;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.databinding.FragmentOrdenesAdminBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.admin.adapter.OrdenAdminAdapter;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.data.UsuarioPublicoRepository;
import com.dramos.pits360.data.UsuarioPublicoRepositoryImpl;
import com.dramos.pits360.model.User;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class OrdenesAdminFragment extends Fragment {

    private FragmentOrdenesAdminBinding binding;
    private OrdenRepository ordenRepository;
    private OrdenAdminAdapter adapter;
    private UsuarioPublicoRepository usuarios;
    private TextView[] chips;
    private boolean catalogosListos;

    /** Fecha descendente; a igual fecha, numero descendente. El orden del API no se usa. */
    static final Comparator<Orden> ORDEN_RECIENTE = (a, b) -> {
        int fecha = nz(b.fecha).compareTo(nz(a.fecha));
        return fecha != 0 ? fecha : nz(b.numero).compareTo(nz(a.numero));
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOrdenesAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());
        usuarios = UsuarioPublicoRepositoryImpl.getInstance(requireContext());

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        adapter = new OrdenAdminAdapter();
        adapter.setOnOrdenClickListener(ordenId -> {
            Bundle args = new Bundle();
            args.putString("ordenId", ordenId);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_ordenesAdminFragment_to_detalleOtAdminFragment, args);
        });

        binding.recyclerOrdenes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerOrdenes.setAdapter(adapter);

        chips = new TextView[]{binding.chipTodas, binding.chipRecibido, binding.chipAsignadas,
                binding.chipEnProceso, binding.chipFinalizadas, binding.chipEntregadas};

        // Filtros: el estado se filtra con el mismo vocabulario que pintan las tarjetas.
        binding.chipTodas.setOnClickListener(v -> aplicarFiltro(binding.chipTodas, null));
        binding.chipRecibido.setOnClickListener(v ->
                aplicarFiltro(binding.chipRecibido, OrdenAdminAdapter.EST_RECIBIDA));
        binding.chipAsignadas.setOnClickListener(v ->
                aplicarFiltro(binding.chipAsignadas, OrdenAdminAdapter.EST_ASIGNADA));
        binding.chipEnProceso.setOnClickListener(v ->
                aplicarFiltro(binding.chipEnProceso, OrdenAdminAdapter.EST_EN_PROCESO));
        binding.chipFinalizadas.setOnClickListener(v ->
                aplicarFiltro(binding.chipFinalizadas, OrdenAdminAdapter.EST_TERMINADA));
        binding.chipEntregadas.setOnClickListener(v ->
                aplicarFiltro(binding.chipEntregadas, OrdenAdminAdapter.EST_FINALIZADA));

        // Buscador
        binding.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.setBusqueda(s != null ? s.toString() : "");
                refrescarEstado();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        // FAB "Nueva OT": la cita se convierte desde Solicitudes.
        binding.fabNuevaOt.setOnClickListener(v ->
                Navigation.findNavController(requireView())
                        .navigate(R.id.action_ordenesAdminFragment_to_solicitudesFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (catalogosListos) {
            cargarOrdenes();
            return;
        }
        CatalogoPrecarga.cargar(requireContext(), (talleres, servicios, vehiculos) -> {
            if (!isAdded() || binding == null) return;
            catalogosListos = true;
            cargarOrdenes();
        });
    }

    private void cargarOrdenes() {
        // El skeleton solo aparece cuando no hay lista previa (primer load sin cache).
        if (adapter.getItemCount() == 0) {
            binding.recyclerOrdenes.setVisibility(View.GONE);
            binding.tvEmpty.setVisibility(View.GONE);
            Cargando.lista(binding.boxLoading);
        }

        ordenRepository.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                if (!isAdded() || binding == null) return;
                List<Orden> ordenadas = new ArrayList<>(result);
                Collections.sort(ordenadas, ORDEN_RECIENTE);
                adapter.setOrdenes(ordenadas);
                resolverNombres(ordenadas);
                actualizarContadoresChips();
                refrescarEstado();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoading);
                binding.progress.setVisibility(View.GONE);
                binding.tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    /** La orden solo trae usuarioId/tecnicoId: los nombres se piden al API. */
    private void resolverNombres(List<Orden> ordenes) {
        List<String> ids = new ArrayList<>();
        for (Orden o : ordenes) {
            if (o.usuarioId != null && !ids.contains(o.usuarioId)) ids.add(o.usuarioId);
            if (o.tecnicoId != null && !ids.contains(o.tecnicoId)) ids.add(o.tecnicoId);
        }
        if (ids.isEmpty()) return;

        final Map<String, String> nombres = new HashMap<>();
        final AtomicInteger pendientes = new AtomicInteger(ids.size());
        for (String id : ids) {
            usuarios.getUsuario(id, new Callback<User>() {
                @Override
                public void onSuccess(User user) {
                    if (user != null && user.nombre != null && !user.nombre.isEmpty()) {
                        nombres.put(id, user.nombre);
                    }
                    listo(pendientes, nombres);
                }

                @Override
                public void onError(String message) {
                    listo(pendientes, nombres);
                }
            });
        }
    }

    /** Pinta cuando responde el ultimo usuario; un id sin nombre cae al id crudo. */
    private void listo(AtomicInteger pendientes, Map<String, String> nombres) {
        if (pendientes.decrementAndGet() != 0) return;
        if (!isAdded() || binding == null) return;
        adapter.setNombresUsuarios(nombres);
    }

    /** Aplica filtro de estado + repinta la pastilla activa. */
    private void aplicarFiltro(View chipActiva, String estado) {
        adapter.setFiltroEstado(estado);
        AdminFiltros.seleccionar(requireContext(), chips, chipActiva);
        refrescarEstado();
    }

    /** Contadores sobre la lista completa, no sobre el filtro activo. */
    private void actualizarContadoresChips() {
        binding.chipTodas.setText(getString(R.string.admin_ordenes_filtro_todas)
                + " (" + adapter.contarPorEstado(null) + ")");
        binding.chipRecibido.setText(getString(R.string.ordenes_chip_recibido)
                + " (" + adapter.contarPorEstado(OrdenAdminAdapter.EST_RECIBIDA) + ")");
        binding.chipAsignadas.setText(getString(R.string.adm_ordenes_f_asignada)
                + " (" + adapter.contarPorEstado(OrdenAdminAdapter.EST_ASIGNADA) + ")");
        binding.chipEnProceso.setText(getString(R.string.admin_ordenes_filtro_en_proceso)
                + " (" + adapter.contarPorEstado(OrdenAdminAdapter.EST_EN_PROCESO) + ")");
        binding.chipFinalizadas.setText(getString(R.string.admin_ordenes_filtro_finalizadas)
                + " (" + adapter.contarPorEstado(OrdenAdminAdapter.EST_TERMINADA) + ")");
        binding.chipEntregadas.setText(getString(R.string.admin_ordenes_filtro_entregadas)
                + " (" + adapter.contarPorEstado(OrdenAdminAdapter.EST_FINALIZADA) + ")");
    }

    private void refrescarEstado() {
        binding.progress.setVisibility(View.GONE);
        Cargando.listo(binding.boxLoading);
        boolean vacio = adapter.getItemCount() == 0;
        binding.recyclerOrdenes.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.tvEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
    }

    /** Fecha o numero ausente ordena como cadena vacia, no rompe el comparador. */
    private static String nz(String valor) {
        return valor != null ? valor : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
