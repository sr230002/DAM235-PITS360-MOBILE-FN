package com.dramos.pits360.ui.cliente;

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
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.databinding.FragmentDirectorioBinding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.cliente.adapter.TallerAdapter;
import com.dramos.pits360.ui.common.Cargando;
import java.util.ArrayList;
import java.util.List;

public class DirectorioFragment extends Fragment {

    private FragmentDirectorioBinding binding;
    private TallerAdapter adapter;
    private TallerRepository tallerRepository;
    private ServicioRepository servicioRepository;
    private final List<Taller> talleres = new ArrayList<>();
    private final List<Servicio> servicios = new ArrayList<>();
    private String ciudadFiltro;
    private String categoriaFiltro;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDirectorioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());
        servicioRepository = new ServicioRepositoryImpl(requireContext().getApplicationContext());

        Pits360Ui.setupTopBar(binding.topAppBar, binding.getRoot());


        adapter = new TallerAdapter();
        adapter.setOnTallerActionsListener(new TallerAdapter.OnTallerActionsListener() {
            @Override
            public void onTallerClick(Taller taller) {
                Bundle args = new Bundle();
                args.putString("tallerId", taller.id);
                Navigation.findNavController(requireView())
                        .navigate(R.id.action_directorioFragment_to_detalleTallerFragment, args);
            }

            @Override
            public void onAgendar(Taller taller) {
                Bundle args = new Bundle();
                args.putString("tallerId", taller.id);
                Navigation.findNavController(requireView())
                        .navigate(R.id.action_directorioFragment_to_reservaPaso1Fragment, args);
            }

            @Override
            public void onVerMapa(Taller taller) {
                // Mapa externo - no implementado en esta fase
            }
        });

        binding.rvTalleres.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTalleres.setAdapter(adapter);

        binding.chipZona.setOnClickListener(v -> elegirFiltro(
                R.string.directorio_filtro_zona, DirectorioFiltro.ciudades(talleres), true));
        binding.chipEspecialidad.setOnClickListener(v -> elegirFiltro(
                R.string.directorio_filtro_especialidad, DirectorioFiltro.categorias(servicios), false));
        binding.chipTodos.setOnClickListener(v -> limpiarFiltros());
        binding.etBuscador.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                aplicarFiltros();
            }
        });

        cargarTalleres();
        cargarServicios();
    }

    /** Room primero (pinta ya); el repo solo pide red si la cache tiene mas de 60 s. */
    private void cargarTalleres() {
        if (talleres.isEmpty()) Cargando.lista(binding.boxLoading);
        tallerRepository.getTalleresDeCache(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                pintarTalleres(result);
            }

            @Override
            public void onError(String message) {
                // Sin cache: la red llena la lista.
            }
        });
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                pintarTalleres(result);
            }

            @Override
            public void onError(String message) {
                if (isAdded() && binding != null) Cargando.listo(binding.boxLoading);
                aplicarFiltros();
            }
        });
    }

    private void pintarTalleres(List<Taller> result) {
        if (!isAdded() || binding == null) {
            return;
        }
        talleres.clear();
        talleres.addAll(result);
        Cargando.listo(binding.boxLoading);
        aplicarFiltros();
    }

    private void cargarServicios() {
        servicioRepository.getServiciosDeCache(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                pintarServicios(result);
            }

            @Override
            public void onError(String message) {
                // Sin cache: la red llena la lista.
            }
        });
        servicioRepository.getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                pintarServicios(result);
            }

            @Override
            public void onError(String message) {
                // Sin servicios el filtro de especialidad no devuelve coincidencias.
            }
        });
    }

    private void pintarServicios(List<Servicio> result) {
        if (!isAdded() || binding == null) {
            return;
        }
        servicios.clear();
        servicios.addAll(result);
        aplicarFiltros();
    }

    /** Dialogo con los valores reales de Room/API. La primera opcion limpia el filtro. */
    private void elegirFiltro(int titulo, List<String> valores, boolean esCiudad) {
        if (binding == null) {
            return;
        }
        if (valores.isEmpty()) {
            limpiarFiltro(esCiudad);
            return;
        }
        String todas = getString(R.string.directorio_filtro_todas);
        String[] opciones = new String[valores.size() + 1];
        opciones[0] = todas;
        for (int i = 0; i < valores.size(); i++) {
            opciones[i + 1] = valores.get(i);
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(titulo)
                .setItems(opciones, (dialog, which) -> {
                    if (binding == null) {
                        return;
                    }
                    if (esCiudad) {
                        ciudadFiltro = which == 0 ? null : opciones[which];
                    } else {
                        categoriaFiltro = which == 0 ? null : opciones[which];
                    }
                    aplicarFiltros();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void limpiarFiltro(boolean esCiudad) {
        if (esCiudad) {
            ciudadFiltro = null;
        } else {
            categoriaFiltro = null;
        }
        aplicarFiltros();
    }

    private void limpiarFiltros() {
        ciudadFiltro = null;
        categoriaFiltro = null;
        if (binding != null) {
            binding.etBuscador.setText("");
        }
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        if (binding == null) {
            return;
        }
        String texto = binding.etBuscador.getText() != null
                ? binding.etBuscador.getText().toString() : "";
        List<Taller> filtrados = DirectorioFiltro.filtrar(talleres, servicios,
                ciudadFiltro, categoriaFiltro, texto);

        binding.tvChipZona.setText(ciudadFiltro != null
                ? ciudadFiltro : getString(R.string.directorio_filtro_zona));
        binding.chipEspecialidad.setText(categoriaFiltro != null
                ? categoriaFiltro : getString(R.string.directorio_filtro_especialidad));
        binding.chipZona.setSelected(ciudadFiltro != null);
        binding.chipEspecialidad.setSelected(categoriaFiltro != null);
        binding.chipTodos.setSelected(ciudadFiltro == null && categoriaFiltro == null);
        binding.tvContador.setText(getString(R.string.directorio_contador, filtrados.size()));
        binding.tvVacio.setVisibility(filtrados.isEmpty() ? View.VISIBLE : View.GONE);

        adapter.setTalleres(filtrados);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
