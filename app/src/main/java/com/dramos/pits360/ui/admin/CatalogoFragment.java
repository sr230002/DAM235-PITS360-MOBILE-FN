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
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.databinding.FragmentCatalogoBinding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.admin.adapter.ServicioCatalogoAdapter;
import com.dramos.pits360.ui.common.Cargando;
import com.google.android.material.snackbar.Snackbar;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** D6-Catalogo-Servicios: lista real, edicion, baja logica y alta por taller. */
public class CatalogoFragment extends Fragment {

    private static final int FILTRO_TODOS = 0;
    private static final int FILTRO_EXPRESS = 1;
    private static final int FILTRO_DIAGNOSTICOS = 2;

    private FragmentCatalogoBinding binding;
    private ServicioRepository servicioRepository;
    private AdminCatalogoRepository adminRepository;
    private ServicioCatalogoAdapter adapter;
    /** Callback del alta/edicion en espera del taller elegido en el sheet. */
    private OnTaller pendienteTaller;

    private final List<Servicio> todas = new ArrayList<>();
    private String busqueda = "";
    private int filtroActual = FILTRO_TODOS;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCatalogoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        servicioRepository = new ServicioRepositoryImpl(requireContext().getApplicationContext());
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext().getApplicationContext());

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        adapter = new ServicioCatalogoAdapter();
        binding.recyclerServicios.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerServicios.setAdapter(adapter);

        adapter.setOnServicioClickListener(new ServicioCatalogoAdapter.OnServicioClickListener() {
            @Override
            public void onEditar(Servicio servicio) {
                editar(servicio);
            }

            @Override
            public void onEliminar(Servicio servicio) {
                confirmarEliminar(servicio);
            }
        });

        binding.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                busqueda = s != null ? s.toString().toLowerCase(Locale.getDefault()) : "";
                aplicarFiltro();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        binding.chipTodos.setOnClickListener(v -> seleccionarFiltro(FILTRO_TODOS, binding.chipTodos));
        binding.chipExpress.setOnClickListener(v ->
                seleccionarFiltro(FILTRO_EXPRESS, binding.chipExpress));
        binding.chipDiagnosticos.setOnClickListener(v ->
                seleccionarFiltro(FILTRO_DIAGNOSTICOS, binding.chipDiagnosticos));

        binding.fabAgregar.setOnClickListener(v ->
                pedirTaller(tallerId -> navegarServicioForm(tallerId, null)));

        // El sheet devuelve el taller elegido; el callback decide si es alta o edicion.
        getParentFragmentManager().setFragmentResultListener(TalleresSheetFragment.RESULT_KEY,
                getViewLifecycleOwner(), (requestKey, result) -> {
                    String tallerId = result.getString(TalleresSheetFragment.RESULT_ID);
                    if (tallerId != null && pendienteTaller != null) {
                        pendienteTaller.onTaller(tallerId);
                        pendienteTaller = null;
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarServicios();
    }

    private void editar(Servicio servicio) {
        if (servicio.tallerId != null && !servicio.tallerId.isEmpty()) {
            navegarServicioForm(servicio.tallerId, servicio.id);
        } else {
            pedirTaller(tallerId -> navegarServicioForm(tallerId, servicio.id));
        }
    }

    private void confirmarEliminar(Servicio servicio) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.cat_eliminar_servicio)
                .setMessage(getString(R.string.cat_eliminar_servicio_msg, servicio.nombre))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> desactivar(servicio))
                .show();
    }

    /** Baja logica: el API no expone DELETE de servicio, se actualiza con activo=false. */
    private void desactivar(Servicio servicio) {
        ServicioEntity entity = new ServicioEntity();
        entity.id = servicio.id;
        entity.tallerId = servicio.tallerId;
        entity.categoria = servicio.categoria;
        entity.nombre = servicio.nombre;
        entity.descripcion = servicio.descripcion;
        entity.precio = servicio.precio;
        entity.duracion = servicio.duracion;
        entity.fotoUrl = servicio.fotoUrl;
        entity.activo = false;

        adminRepository.actualizarServicio(servicio.id, entity, new Callback<ServicioEntity>() {
            @Override
            public void onSuccess(ServicioEntity result) {
                if (!isAdded() || binding == null) return;
                Snackbar.make(binding.getRoot(), R.string.cat_servicio_desactivado,
                        Snackbar.LENGTH_SHORT).show();
                cargarServicios();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private interface OnTaller {
        void onTaller(String tallerId);
    }

    private void pedirTaller(OnTaller onTaller) {
        pendienteTaller = onTaller;
        new TalleresSheetFragment().show(getParentFragmentManager(), "talleres");
    }

    private void navegarServicioForm(String tallerId, @Nullable String servicioId) {
        Bundle args = new Bundle();
        args.putString("tallerId", tallerId);
        if (servicioId != null) {
            args.putString("servicioId", servicioId);
        }
        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.servicioFormFragment, args);
    }

    private void seleccionarFiltro(int filtro, View chip) {
        filtroActual = filtro;
        AdminFiltros.seleccionar(requireContext(), new View[]{
                binding.chipTodos, binding.chipExpress, binding.chipDiagnosticos}, chip);
        aplicarFiltro();
    }

    private void cargarServicios() {
        binding.progress.setVisibility(View.GONE);
        if (todas.isEmpty()) Cargando.lista(binding.boxLoading);
        servicioRepository.getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoading);
                todas.clear();
                todas.addAll(result);
                actualizarContadores();
                aplicarFiltro();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoading);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void actualizarContadores() {
        int activos = 0;
        int express = 0;
        int diagnosticos = 0;
        for (Servicio servicio : todas) {
            if (!servicio.activo) continue;
            activos++;
            if (esExpress(servicio)) express++;
            if (esDiagnostico(servicio)) diagnosticos++;
        }
        binding.contTodos.setText(String.valueOf(activos));
        binding.contExpress.setText(String.valueOf(express));
        binding.contDiagnosticos.setText(String.valueOf(diagnosticos));
    }

    private void aplicarFiltro() {
        List<Servicio> filtrados = new ArrayList<>();
        for (Servicio servicio : todas) {
            if (!servicio.activo) continue;
            if (!busqueda.isEmpty() && !texto(servicio).contains(busqueda)) continue;
            if (filtroActual == FILTRO_EXPRESS && !esExpress(servicio)) continue;
            if (filtroActual == FILTRO_DIAGNOSTICOS && !esDiagnostico(servicio)) continue;
            filtrados.add(servicio);
        }
        adapter.setServicios(filtrados);
        Cargando.listo(binding.boxLoading);
        boolean vacio = filtrados.isEmpty();
        binding.recyclerServicios.setVisibility(vacio ? View.GONE : View.VISIBLE);
        binding.tvEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
    }

    // La categoria del servicio manda; sin coincidencia se mira el texto del nombre/descripcion.
    private static boolean esExpress(Servicio servicio) {
        String categoria = categoria(servicio);
        if (categoria.contains("express") || categoria.contains("mantenimiento")) return true;
        return texto(servicio).contains("express") || texto(servicio).contains("rapid");
    }

    private static boolean esDiagnostico(Servicio servicio) {
        if (categoria(servicio).contains("diagnos")) return true;
        return texto(servicio).contains("diagnos");
    }

    private static String categoria(Servicio servicio) {
        return normalizar(servicio.categoria != null ? servicio.categoria : "");
    }

    private static String texto(Servicio servicio) {
        String nombre = servicio.nombre != null ? servicio.nombre : "";
        String descripcion = servicio.descripcion != null ? servicio.descripcion : "";
        return normalizar(nombre + " " + descripcion);
    }

    /** Sin tildes y en minusculas, para comparar contra las categorias de la API. */
    private static String normalizar(String valor) {
        String plano = Normalizer.normalize(valor, Normalizer.Form.NFD);
        return plano.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.getDefault());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
