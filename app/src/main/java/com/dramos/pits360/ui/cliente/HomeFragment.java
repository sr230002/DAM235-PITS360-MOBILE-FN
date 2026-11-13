package com.dramos.pits360.ui.cliente;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.databinding.FragmentHomeBinding;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.cliente.viewmodel.HomeViewModel;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Home cliente: vehiculo, proxima cita y sync con datos reales. */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());
        viewModel = new HomeViewModel(requireContext());

        binding.accesoGaraje.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_garajeFragment));
        binding.accesoOrdenes.setOnClickListener(v -> {
            // Misma pantalla de citas, abierta en el segmento de ordenes.
            Bundle args = new Bundle();
            args.putString("tab", "ordenes");
            Navigation.findNavController(v)
                    .navigate(R.id.action_homeFragment_to_misCitasFragment, args);
        });
        binding.accesoTaller.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_directorioFragment));
        binding.accesoCita.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_directorioFragment));
        binding.tvVerTodas.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_homeFragment_to_misCitasFragment));
        binding.btnAgendar.setOnClickListener(v -> agendar());
        binding.btnAgendarVacio.setOnClickListener(v -> agendar());
        binding.btnAgregarVehiculo.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.anadirVehiculoFragment));

        binding.cardGarantia.setVisibility(View.GONE);
        // No hay dato de mantenimiento: la barra sugeriria un avance falso.
        binding.heroProgreso.setVisibility(View.GONE);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Room primero: pinta con lo cacheado y el repo decide si toca red.
        viewModel.loadHomeDataDeCache(new HomeViewModelCallback());
        viewModel.loadHomeData(new HomeViewModelCallback());
    }

    private void agendar() {
        // Paso 1 exige taller y servicio: se eligen en el directorio.
        Navigation.findNavController(requireView())
                .navigate(R.id.action_homeFragment_to_directorioFragment);
    }

    private class HomeViewModelCallback implements com.dramos.pits360.data.Callback<HomeViewModel.HomeData> {
        @Override
        public void onSuccess(HomeViewModel.HomeData data) {
            if (!isAdded() || binding == null) return;
            pintarSync(data);
            pintarVehiculo(data);
            pintarCita(data);
        }

        @Override
        public void onError(String message) {
            // El ViewModel ya entrega datos parciales; no hay error de pantalla.
        }
    }

    private void pintarSync(HomeViewModel.HomeData data) {
        binding.tvSyncModo.setText(data.online
                ? R.string.home_sync_online : R.string.home_sync_offline);
        if (data.lastSyncAt > 0) {
            String hora = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    .format(new Date(data.lastSyncAt));
            binding.tvSyncTime.setText(getString(R.string.home_sync_time_fmt, hora));
        } else {
            binding.tvSyncTime.setText(R.string.home_sin_sincronizar);
        }
        binding.tvAccesoGarajeSub.setText(
                getString(R.string.home_vehiculos_fmt, data.vehiculosCount));
    }

    private void pintarVehiculo(HomeViewModel.HomeData data) {
        if (data.vehiculo == null) {
            binding.heroVehiculo.setVisibility(View.GONE);
            binding.btnAgregarVehiculo.setVisibility(View.VISIBLE);
            return;
        }
        binding.heroVehiculo.setVisibility(View.VISIBLE);
        binding.btnAgregarVehiculo.setVisibility(View.GONE);

        Vehiculo vehiculo = data.vehiculo;
        String modelo = modelo(vehiculo);
        binding.tvHeroModelo.setText(modelo);
        binding.tvHeroAviso.setText(R.string.home_hero_aviso);
        binding.tvHeroTitulo.setText(vehiculo.placa != null && !vehiculo.placa.isEmpty()
                ? getString(R.string.home_hero_placa_fmt, vehiculo.placa) : modelo);
        binding.tvHeroOdometro.setText(getString(R.string.home_hero_odometro_fmt,
                NumberFormat.getIntegerInstance(Locale.US).format(vehiculo.kilometraje)));

        boolean hayTaller = data.tallerNombre != null && !data.tallerNombre.isEmpty();
        binding.tvHeroTaller.setVisibility(hayTaller ? View.VISIBLE : View.GONE);
        if (hayTaller) binding.tvHeroTaller.setText(data.tallerNombre);
    }

    private void pintarCita(HomeViewModel.HomeData data) {
        binding.tvCitasContador.setText(
                getString(R.string.home_citas_contador_fmt, data.citasActivas));

        Cita cita = data.proximaCita;
        if (cita == null) {
            binding.cardCita.setVisibility(View.GONE);
            binding.layoutSinCitas.setVisibility(View.VISIBLE);
            return;
        }
        binding.cardCita.setVisibility(View.VISIBLE);
        binding.layoutSinCitas.setVisibility(View.GONE);

        binding.tvCitaTaller.setText(texto(data.tallerNombre));
        binding.tvCitaDir.setText(texto(data.tallerDireccion));
        binding.tvCitaEstado.setText(estado(cita.estado));
        binding.tvCitaServicio.setText(texto(data.servicioNombre));
        binding.tvCitaFecha.setText(fecha(cita.fecha, cita.hora));
        binding.tvPlacaCita.setText(cita.vehiculo != null
                ? texto(cita.vehiculo.placa) : "");
    }

    private String estado(String estado) {
        if ("PROGRAMADA".equals(estado)) return getString(R.string.home_cita_estado_programada);
        if ("CONFIRMADA".equals(estado)) return getString(R.string.home_cita_estado_confirmada);
        return texto(estado);
    }

    private static String fecha(String fecha, String hora) {
        String texto = texto(fecha);
        try {
            Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(texto);
            String dia = new SimpleDateFormat("dd MMM", new Locale("es", "ES")).format(parsed);
            return hora != null && !hora.isEmpty() ? dia + ", " + hora : dia;
        } catch (Exception e) {
            return (texto + " " + texto(hora)).trim();
        }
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
        return sb.toString();
    }

    private static String texto(String valor) {
        return valor != null ? valor : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
