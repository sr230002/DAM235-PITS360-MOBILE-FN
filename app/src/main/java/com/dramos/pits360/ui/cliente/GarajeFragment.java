package com.dramos.pits360.ui.cliente;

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
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.databinding.FragmentGarajeBinding;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.cliente.adapter.VehiculoAdapter;
import com.dramos.pits360.ui.cliente.viewmodel.GarajeViewModel;
import com.dramos.pits360.ui.common.Cargando;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class GarajeFragment extends Fragment {

    private FragmentGarajeBinding binding;
    private GarajeViewModel viewModel;
    private VehiculoAdapter adapter;
    private final List<Vehiculo> vehiculos = new java.util.ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentGarajeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());
        viewModel = new GarajeViewModel(requireContext());

        adapter = new VehiculoAdapter();
        adapter.setOnVehiculoActionsListener(vehiculo -> {
            Bundle args = new Bundle();
            args.putString("vehiculoId", vehiculo.id);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_garajeFragment_to_detalleVehiculoFragment, args);
        });
        adapter.setOnAgendarListener(vehiculo -> {
            Bundle args = new Bundle();
            args.putString("vehiculoId", vehiculo.id);
            Navigation.findNavController(requireView())
                    .navigate(R.id.action_garajeFragment_to_reservaPaso1Fragment, args);
        });
        binding.rvVehiculos.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvVehiculos.setAdapter(adapter);

        binding.etBuscador.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                aplicarFiltro();
            }
        });

        binding.btnAnadirVehiculo.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_garajeFragment_to_anadirVehiculoFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Al volver del formulario, refrescar: la lista no se recrea sola.
        if (binding != null && viewModel != null) {
            cargarVehiculos();
        }
    }

    /** Room primero (pinta ya); el repo solo pide red si la cache tiene mas de 60 s. */
    private void cargarVehiculos() {
        if (adapter.getItemCount() == 0) Cargando.lista(binding.boxLoading);
        Callback<List<Vehiculo>> pintar = new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> resultado) {
                if (isAdded() && binding != null) {
                    Cargando.listo(binding.boxLoading);
                    vehiculos.clear();
                    vehiculos.addAll(resultado);
                    aplicarFiltro();
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded() && binding != null) {
                    Cargando.listo(binding.boxLoading);
                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                }
            }
        };
        viewModel.loadVehiculosDeCache(pintar);
        viewModel.loadVehiculos(pintar);
    }

    /** Filtro en vivo por marca/modelo (el modelo no tiene nickname en la app). */
    private void aplicarFiltro() {
        if (binding == null) return;
        String q = binding.etBuscador.getText().toString().trim().toLowerCase(java.util.Locale.ROOT);
        List<Vehiculo> filtrados = new java.util.ArrayList<>();
        for (Vehiculo v : vehiculos) {
            if (q.isEmpty() || (v.marca + " " + v.modelo + " " + v.placa)
                    .toLowerCase(java.util.Locale.ROOT).contains(q)) {
                filtrados.add(v);
            }
        }
        adapter.setVehiculos(filtrados);
        binding.tvVacio.setVisibility(filtrados.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
