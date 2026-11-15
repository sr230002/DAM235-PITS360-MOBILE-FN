package com.dramos.pits360.ui.tecnico;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CatalogoPrecarga;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.databinding.FragmentTecnicoOrdenesBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.tecnico.adapter.TecnicoOrdenAdapter;
import java.util.ArrayList;
import java.util.List;

public class TecnicoOrdenesFragment extends Fragment {

    private static final int FILTRO_TODAS = 0;
    private static final int FILTRO_EN_PROCESO = 1;
    private static final int FILTRO_RECIBIDO = 2;
    private static final int FILTRO_FINALIZADO = 3;

    private FragmentTecnicoOrdenesBinding binding;
    private OrdenRepository ordenRepository;
    private TecnicoOrdenAdapter adapter;

    private final List<Orden> todas = new ArrayList<>();
    private int filtroActual = FILTRO_TODAS;
    private boolean catalogosListos;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTecnicoOrdenesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // El servidor ya acota GET /ordenes a las ordenes del tecnico del JWT.
        ordenRepository = new OrdenRepositoryImpl(requireContext().getApplicationContext());

        // Destino principal del rol: hamburguesa (drawer), no flecha atras.
        Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());

        adapter = new TecnicoOrdenAdapter();
        adapter.setOnOrdenClickListener(orden -> {
            Bundle args = new Bundle();
            args.putString("ordenId", orden.id);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_tecnicoOrdenesFragment_to_tecnicoDetalleOtFragment, args);
        });

        binding.recyclerOrdenes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerOrdenes.setAdapter(adapter);

        binding.filtroTodas.setOnClickListener(v -> seleccionarFiltro(FILTRO_TODAS));
        binding.filtroEnProceso.setOnClickListener(v -> seleccionarFiltro(FILTRO_EN_PROCESO));
        binding.filtroRecibido.setOnClickListener(v -> seleccionarFiltro(FILTRO_RECIBIDO));
        binding.filtroFinalizado.setOnClickListener(v -> seleccionarFiltro(FILTRO_FINALIZADO));
        binding.filtroTodas.setSelected(true);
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
        binding.progress.setVisibility(View.VISIBLE);
        binding.recyclerOrdenes.setVisibility(View.GONE);
        binding.tvEmpty.setVisibility(View.GONE);

        ordenRepository.getOrdenes(new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                if (!isAdded() || binding == null) return;
                todas.clear();
                todas.addAll(result);
                aplicarFiltro();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                todas.clear();
                actualizarContadores();
                adapter.setOrdenes(new ArrayList<>());
                binding.progress.setVisibility(View.GONE);
                binding.tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void seleccionarFiltro(int filtro) {
        filtroActual = filtro;
        // Un solo chip activo: limpia todos y marca el elegido.
        binding.filtroTodas.setSelected(false);
        binding.filtroEnProceso.setSelected(false);
        binding.filtroRecibido.setSelected(false);
        binding.filtroFinalizado.setSelected(false);
        if (filtro == FILTRO_TODAS) binding.filtroTodas.setSelected(true);
        else if (filtro == FILTRO_EN_PROCESO) binding.filtroEnProceso.setSelected(true);
        else if (filtro == FILTRO_RECIBIDO) binding.filtroRecibido.setSelected(true);
        else binding.filtroFinalizado.setSelected(true);
        aplicarFiltro();
    }

    /** Estados que cuentan como "recibido" para el tecnico. */
    private static boolean esPendiente(String estado) {
        return "ASIGNADA".equals(estado) || "RECIBIDA".equals(estado);
    }

    /** Estados que cuentan como "finalizado" para el tecnico. */
    private static boolean esFinalizada(String estado) {
        return "TERMINADA".equals(estado) || "PAGADA".equals(estado)
                || "FINALIZADA".equals(estado) || "COMPLETADA".equals(estado);
    }

    private void actualizarContadores() {
        int total = todas.size();
        int enProceso = 0;
        int pendientes = 0;
        int terminadas = 0;
        for (Orden orden : todas) {
            String estado = orden.estado != null ? orden.estado : "";
            if ("EN_PROCESO".equals(estado)) enProceso++;
            if (esPendiente(estado)) pendientes++;
            if (esFinalizada(estado)) terminadas++;
        }
        binding.tvJornadaTodas.setText(String.valueOf(total));
        binding.tvJornadaEnProceso.setText(String.valueOf(enProceso));
        binding.tvJornadaPendiente.setText(String.valueOf(pendientes));
        binding.tvJornadaCompletas.setText(String.valueOf(terminadas));
        int pct = total == 0 ? -1 : Math.round(terminadas * 100f / total);
        binding.tvJornadaPct.setText(pct < 0 ? "—" : pct + "%");
        binding.filtroTodasCount.setText(String.valueOf(total));
        binding.filtroEnProcesoCount.setText("(" + enProceso + ")");
        binding.filtroRecibidoCount.setText("(" + pendientes + ")");
        binding.filtroFinalizadoCount.setText("(" + terminadas + ")");
    }

    private void aplicarFiltro() {
        actualizarContadores();
        List<Orden> filtradas = new ArrayList<>();
        for (Orden o : todas) {
            if (filtroActual == FILTRO_EN_PROCESO && !"EN_PROCESO".equals(o.estado)) continue;
            if (filtroActual == FILTRO_RECIBIDO && !esPendiente(o.estado)) continue;
            if (filtroActual == FILTRO_FINALIZADO && !esFinalizada(o.estado)) continue;
            filtradas.add(o);
        }

        binding.progress.setVisibility(View.GONE);
        adapter.setOrdenes(filtradas);

        boolean vacio = filtradas.isEmpty();
        binding.recyclerOrdenes.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.tvEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
