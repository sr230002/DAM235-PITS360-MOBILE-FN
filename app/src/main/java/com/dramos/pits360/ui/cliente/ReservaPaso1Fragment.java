package com.dramos.pits360.ui.cliente;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.databinding.FragmentReservaPaso1Binding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.admin.ListaSelectSheet;
import com.dramos.pits360.ui.cliente.viewmodel.ReservaViewModel;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;

public class ReservaPaso1Fragment extends Fragment {

    private FragmentReservaPaso1Binding binding;
    private ReservaViewModel viewModel;
    private String vehiculoIdArg;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReservaPaso1Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        viewModel = new ViewModelProvider(requireActivity()).get(ReservaViewModel.class);

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        leerArgs();
        loadVehiculos();
        loadServicios();
        pintarTaller();

        getParentFragmentManager().setFragmentResultListener(ListaSelectSheet.RESULT_KEY,
                getViewLifecycleOwner(), (key, resultado) -> {
                    String tallerId = resultado.getString(ListaSelectSheet.RESULT_ID);
                    if (tallerId == null || binding == null) return;
                    // Otro taller invalida el servicio elegido: se recarga la lista.
                    viewModel.setDestino(tallerId, null);
                    pintarTaller();
                    loadServicios();
                });
        binding.cardTallerSelector.setOnClickListener(v -> abrirSelectorTaller());

        binding.btnSiguiente.setOnClickListener(v -> {
            if (viewModel.getSelectedVehiculo() == null) {
                snack(R.string.reserva_selecciona_vehiculo);
                return;
            }
            if (viewModel.getTallerId() == null) {
                snack(R.string.reserva_selecciona_taller);
                return;
            }
            if (viewModel.getSelectedServicio() == null) {
                snack(R.string.reserva_selecciona_servicio);
                return;
            }
            v.setEnabled(false);
            Bundle args = new Bundle();
            args.putString("tallerId", viewModel.getTallerId());
            args.putString("servicioId", viewModel.getServicioId());
            args.putString("vehiculoId", viewModel.getSelectedVehiculo().id);
            args.putString("fecha", viewModel.getSelectedFechaIso());
            Navigation.findNavController(v)
                    .navigate(R.id.action_reservaPaso1Fragment_to_reservaPaso2Fragment, args);
        });

        binding.btnAnadirVehiculo.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_reservaPaso1Fragment_to_anadirVehiculoFragment));

        binding.btnOtrosTalleres.setOnClickListener(v ->
                Navigation.findNavController(v)
                        .navigate(R.id.action_reservaPaso1Fragment_to_directorioFragment));
    }

    private void leerArgs() {
        Bundle args = getArguments();
        if (args == null) return;
        viewModel.setDestino(args.getString("tallerId"), args.getString("servicioId"));
        vehiculoIdArg = args.getString("vehiculoId");
        viewModel.setSelectedFechaIso(args.getString("fecha"));
        viewModel.setVehiculoId(vehiculoIdArg);
    }

    private void loadVehiculos() {
        viewModel.loadVehiculos(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> vehiculos) {
                if (!isAdded() || binding == null) return;
                binding.loVehiculos.removeAllViews();
                Vehiculo preferido = vehiculoPreferido(vehiculos);
                for (Vehiculo v : vehiculos) {
                    addVehiculoCard(v, preferido != null && v.id != null
                            && v.id.equals(preferido.id));
                }
                if (preferido != null) {
                    viewModel.setSelectedVehiculo(preferido);
                }
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private Vehiculo vehiculoPreferido(List<Vehiculo> vehiculos) {
        if (vehiculos.isEmpty()) return null;
        if (vehiculoIdArg != null) {
            for (Vehiculo v : vehiculos) {
                if (vehiculoIdArg.equals(v.id)) return v;
            }
        }
        Vehiculo actual = viewModel.getSelectedVehiculo();
        if (actual != null) {
            for (Vehiculo v : vehiculos) {
                if (actual.id != null && actual.id.equals(v.id)) return v;
            }
        }
        return vehiculos.get(0);
    }

    private void addVehiculoCard(Vehiculo v, boolean seleccionado) {
        View card = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_select_card, binding.loVehiculos, false);
        TextView tvTitulo = card.findViewById(R.id.tv_titulo);
        TextView tvSubtitulo = card.findViewById(R.id.tv_subtitulo);
        tvTitulo.setText(v.marca + " " + v.modelo + " " + v.anio);
        tvSubtitulo.setText(v.placa + " · " + String.format("%,d km", v.kilometraje));
        card.setSelected(seleccionado);

        card.setOnClickListener(view -> {
            viewModel.setSelectedVehiculo(v);
            marcarVehiculo(view);
        });

        binding.loVehiculos.addView(card);
    }

    private void marcarVehiculo(View selected) {
        for (int i = 0; i < binding.loVehiculos.getChildCount(); i++) {
            binding.loVehiculos.getChildAt(i).setSelected(false);
        }
        selected.setSelected(true);
    }

    /** Nombre real del taller en el stepper y en el selector; sin taller queda el aviso. */
    private void pintarTaller() {
        if (viewModel.getTallerId() == null) {
            binding.tvTallerSelector.setText(R.string.reserva_taller_vacio);
            return;
        }
        viewModel.loadTaller(new Callback<Taller>() {
            @Override
            public void onSuccess(Taller taller) {
                if (!isAdded() || binding == null || taller.nombre == null) return;
                binding.tvNavTaller.setText(taller.nombre);
                binding.tvTallerSelector.setText(taller.nombre);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void abrirSelectorTaller() {
        viewModel.loadTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> talleres) {
                if (!isAdded() || binding == null) return;
                if (talleres.isEmpty()) {
                    snack(R.string.reserva_sin_talleres);
                    return;
                }
                List<ListaSelectSheet.Item> items = new ArrayList<>();
                for (Taller t : talleres) {
                    items.add(new ListaSelectSheet.Item(t.id, t.nombre, t.ciudad));
                }
                ListaSelectSheet.newInstance(getString(R.string.reserva_taller),
                                getString(R.string.reserva_taller_sub), viewModel.getTallerId(), items)
                        .show(getParentFragmentManager(), "taller_select");
            }

            @Override
            public void onError(String message) {
                if (isAdded()) snack(R.string.reserva_sin_talleres);
            }
        });
    }

    private void loadServicios() {
        binding.loServicios.removeAllViews();
        viewModel.loadServiciosDelTaller(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> servicios) {
                if (!isAdded() || binding == null) return;
                boolean vacio = servicios.isEmpty();
                binding.tvSinServicios.setText(viewModel.getTallerId() == null
                        ? R.string.reserva_sin_taller_servicios
                        : R.string.detalle_taller_sin_servicios);
                binding.tvSinServicios.setVisibility(vacio ? View.VISIBLE : View.GONE);
                binding.loServicios.setVisibility(vacio ? View.GONE : View.VISIBLE);
                binding.btnOtrosTalleres.setVisibility(vacio ? View.VISIBLE : View.GONE);
                if (vacio) {
                    updateTotal();
                    return;
                }
                Servicio elegido = viewModel.getSelectedServicio();
                if (elegido == null) elegido = servicios.get(0);
                viewModel.setSelectedServicio(elegido);
                for (Servicio s : servicios) {
                    addServicioCard(s, elegido.id != null && elegido.id.equals(s.id));
                }
                updateTotal();
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void addServicioCard(Servicio s, boolean seleccionado) {
        View card = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_select_card, binding.loServicios, false);
        TextView tvTitulo = card.findViewById(R.id.tv_titulo);
        TextView tvSubtitulo = card.findViewById(R.id.tv_subtitulo);
        tvTitulo.setText(s.nombre);
        tvSubtitulo.setText(String.format("~%d min · $%.2f", s.duracion, s.precio));
        card.setSelected(seleccionado);

        card.setOnClickListener(view -> {
            viewModel.setSelectedServicio(s);
            marcarServicio(view);
            updateTotal();
        });

        binding.loServicios.addView(card);
    }

    private void marcarServicio(View selected) {
        for (int i = 0; i < binding.loServicios.getChildCount(); i++) {
            binding.loServicios.getChildAt(i).setSelected(false);
        }
        selected.setSelected(true);
    }

    private void updateTotal() {
        binding.tvTotal.setText(String.format("$%.2f", viewModel.getTotal()));
    }

    private void snack(int mensaje) {
        Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
