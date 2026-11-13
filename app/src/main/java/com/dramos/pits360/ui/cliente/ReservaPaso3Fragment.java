package com.dramos.pits360.ui.cliente;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.databinding.FragmentReservaPaso3Binding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.cliente.viewmodel.ReservaViewModel;
import com.google.android.material.snackbar.Snackbar;

public class ReservaPaso3Fragment extends Fragment {

    private FragmentReservaPaso3Binding binding;
    private ReservaViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReservaPaso3Binding.inflate(inflater, container, false);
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
        pintarResumen();
        pintarTaller();

        binding.btnConfirmar.setOnClickListener(v -> confirmar(v));

        // Toda la fila marca la casilla. El checkbox consume su propio click, asi
        // que este listener solo se dispara al tocar el texto o el relleno.
        binding.loAcepto.setOnClickListener(v ->
                binding.cbCancelacion.setChecked(!binding.cbCancelacion.isChecked()));
    }

    private void leerArgs() {
        Bundle args = getArguments();
        if (args == null) return;
        viewModel.setDestino(args.getString("tallerId"), args.getString("servicioId"));
        viewModel.setVehiculoId(args.getString("vehiculoId"));
        viewModel.setSelectedFechaIso(args.getString("fecha"));
        if (args.getString("hora") != null) {
            viewModel.setSelectedHora(args.getString("hora"));
        }
        viewModel.asegurarServicio();
    }

    private void pintarResumen() {
        Vehiculo vehiculo = viewModel.getSelectedVehiculo();
        binding.tvVehiculo.setText(vehiculo != null
                ? vehiculo.marca + " " + vehiculo.modelo + " " + vehiculo.anio : "");

        Servicio servicio = viewModel.getSelectedServicio();
        binding.tvServicio.setText(servicio != null ? servicio.nombre : "");

        if (viewModel.hasSelectedFecha() && viewModel.getSelectedHora() != null) {
            binding.tvFechaHora.setText(viewModel.getSelectedFechaCorta()
                    + " · " + ReservaViewModel.horaVisible(viewModel.getSelectedHora()));
        }

        String total = String.format("$%.2f", viewModel.getTotal());
        binding.tvTotalPagar.setText(total);
        binding.tvTotalDock.setText(total);
    }

    /** Resumen y stepper con el nombre real del taller; sin dato queda "—". */
    private void pintarTaller() {
        viewModel.loadTaller(new Callback<Taller>() {
            @Override
            public void onSuccess(Taller taller) {
                if (!isAdded() || binding == null || taller.nombre == null) return;
                binding.tvTaller.setText(taller.nombre);
                binding.tvNavTaller.setText(taller.nombre);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void confirmar(View v) {
        if (!binding.cbCancelacion.isChecked()) {
            binding.loAcepto.requestFocus();
            Snackbar.make(((MainActivity) requireActivity()).getBottomNav(),
                    R.string.reserva_acepto_requerido, Snackbar.LENGTH_LONG).show();
            return;
        }
        binding.btnConfirmar.setEnabled(false);
        viewModel.confirmar(new Callback<Cita>() {
            @Override
            public void onSuccess(Cita result) {
                if (!isAdded() || binding == null) return;
                MainActivity activity = (MainActivity) requireActivity();
                Navigation.findNavController(v)
                        .navigate(R.id.action_reservaPaso3Fragment_to_misCitasFragment);
                viewModel.reset();
                Snackbar.make(activity.getBottomNav(), R.string.reserva_confirmado,
                        Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.btnConfirmar.setEnabled(true);
                MainActivity activity = (MainActivity) requireActivity();

                if (CitaRepository.SLOT_OCUPADO.equals(message)) {
                    // Vuelve al paso 2: su onViewCreated recarga los slots ocupados.
                    viewModel.setSelectedHora(null);
                    Navigation.findNavController(v).navigateUp();
                    Snackbar.make(activity.getBottomNav(), R.string.reserva_horario_ocupado,
                            Snackbar.LENGTH_LONG).show();
                    return;
                }

                int texto = CitaRepository.SIN_CONEXION.equals(message)
                        ? R.string.reserva_sin_conexion : 0;
                Snackbar bar = texto != 0
                        ? Snackbar.make(activity.getBottomNav(), texto, Snackbar.LENGTH_LONG)
                        : Snackbar.make(activity.getBottomNav(),
                        message != null ? message : getString(R.string.reserva_error_confirmar),
                        Snackbar.LENGTH_LONG);
                bar.show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
