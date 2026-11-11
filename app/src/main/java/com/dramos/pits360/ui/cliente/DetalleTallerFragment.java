package com.dramos.pits360.ui.cliente;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.HorarioEntity;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.databinding.FragmentDetalleTallerBinding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.common.Fechas;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DetalleTallerFragment extends Fragment {

    private FragmentDetalleTallerBinding binding;
    private ServicioRepository servicioRepository;
    private TallerRepository tallerRepository;
    private AdminCatalogoRepository adminRepository;
    /** La sync con la API fallo: si aun no hay cache, se avisa en vez de ocultar el bloque. */
    private boolean falloRedHorarios;
    /** Taller pintado: los botones de llamar/Waze leen de aqui, sin volver a pedir a la API. */
    private Taller tallerActual;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetalleTallerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        binding.tvGrupoServicios.setText(R.string.detalle_taller_servicios_titulo);
        binding.loGrupoDiagnostico.setVisibility(View.GONE);
        binding.loServiciosDiagnostico.setVisibility(View.GONE);
        binding.tvGaleria.setVisibility(View.GONE);
        binding.tvDisponible.setVisibility(View.GONE);
        binding.cardEstado.setVisibility(View.GONE);
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext().getApplicationContext());

        String tallerId = getArguments() != null ? getArguments().getString("tallerId") : null;
        if (tallerId != null) {
            Cargando.tarjeta(binding.boxLoading);
            binding.boxContent.setVisibility(View.GONE);
            cargarTaller(tallerId);
            cargarHorarios(tallerId);
        }

        servicioRepository = new ServicioRepositoryImpl(requireContext().getApplicationContext());
        servicioRepository.serviciosPorTaller(tallerId, new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> servicios) {
                if (!isAdded() || binding == null) return;
                boolean vacio = servicios.isEmpty();
                binding.tvServiciosVacio.setVisibility(vacio ? View.VISIBLE : View.GONE);
                binding.loServiciosExpress.setVisibility(vacio ? View.GONE : View.VISIBLE);
                for (Servicio s : servicios) {
                    addServicio(binding.loServiciosExpress, s, tallerId);
                }
            }

            @Override
            public void onError(String message) {
            }
        });

        binding.btnAgendar.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("tallerId", tallerId);
            Navigation.findNavController(v)
                    .navigate(R.id.action_detalleTallerFragment_to_reservaPaso1Fragment, args);
        });

        binding.btnMapas.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("tallerId", tallerId);
            Navigation.findNavController(v).navigate(R.id.action_detalleTallerFragment_to_mapFragment, args);
        });

        binding.btnLlamar.setOnClickListener(v -> {
            if (tallerActual == null) return;
            startActivity(new Intent(Intent.ACTION_DIAL,
                    Uri.parse("tel:" + digitosTelefono(tallerActual.telefono))));
        });

        binding.btnWaze.setOnClickListener(v -> abrirWaze());
    }

    private void cargarTaller(String tallerId) {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) return;
                for (Taller taller : result) {
                    if (tallerId.equals(taller.id)) {
                        pintar(taller);
                        return;
                    }
                }
            }

            @Override
            public void onError(String message) {
                if (binding != null) mostrarCargando(false);
            }
        });
    }

    private void mostrarCargando(boolean cargando) {
        if (binding == null) return;
        if (cargando) {
            binding.boxContent.setVisibility(View.GONE);
            Cargando.tarjeta(binding.boxLoading);
        } else {
            Cargando.listo(binding.boxLoading);
            binding.boxContent.setVisibility(View.VISIBLE);
        }
    }

    private void pintar(Taller taller) {
        mostrarCargando(false);
        tallerActual = taller;
        binding.tvNombre.setText(taller.nombre != null ? taller.nombre : "—");
        binding.tvDescripcion.setText(taller.descripcion != null && !taller.descripcion.trim().isEmpty()
                ? taller.descripcion : "—");
        binding.tvDireccion.setText(taller.direccion != null ? taller.direccion : "—");
        binding.tvRating.setText(taller.rating > 0
                ? String.format(Locale.US, "%.1f", taller.rating) : "—");
        boolean tieneTelefono = taller.telefono != null && !taller.telefono.trim().isEmpty();
        binding.loTelefono.setVisibility(tieneTelefono ? View.VISIBLE : View.GONE);
        binding.btnLlamar.setVisibility(tieneTelefono ? View.VISIBLE : View.GONE);
        binding.tvTelTaller.setText(tieneTelefono ? taller.telefono : "");
        ImagenRemota.cargar(binding.ivFotoTaller, CloudinaryUrls.paraDetalle(taller.fotoUrl),
                R.drawable.photo_taller);
    }

    /** Sin coordenadas utiles no se abre nada: Waze marcaria un punto en el mar. */
    private void abrirWaze() {
        if (tallerActual == null
                || (tallerActual.latitud == 0 && tallerActual.longitud == 0)) {
            Snackbar.make(binding.getRoot(), R.string.detalle_taller_sin_coords,
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        String coords = String.format(Locale.US, "%.6f,%.6f",
                tallerActual.latitud, tallerActual.longitud);
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("waze://?ll=" + coords + "&navigate=yes")));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://waze.com/ul?ll=" + coords + "&navigate=yes")));
        }
    }

    /** tel: solo admite digitos y +; "2440-7853" quedaria invalido con guiones. */
    private static String digitosTelefono(String telefono) {
        return telefono != null ? telefono.replaceAll("[^\\d+]", "") : "";
    }

    private void cargarHorarios(String tallerId) {
        // Cache primero: el bloque se pinta desde Room sin esperar a la red.
        AppDatabase.getInstance(requireContext().getApplicationContext()).horarioDao()
                .observeByTaller(tallerId)
                .observe(getViewLifecycleOwner(), horarios -> {
                    if (!isAdded() || binding == null) return;
                    List<HorarioDto> activos = horariosDesdeCache(horarios);
                    if (activos.isEmpty()) {
                        if (falloRedHorarios) {
                            mostrarHorarioSinConexion();
                        } else {
                            binding.loHorarios.setVisibility(View.GONE);
                        }
                        return;
                    }
                    falloRedHorarios = false;
                    mostrarHorarios(activos);
                });

        // Sync en paralelo: en exito el repo escribe Room y el observer de arriba repinta.
        adminRepository.listarHorarios(tallerId, new Callback<List<HorarioDto>>() {
            @Override
            public void onSuccess(List<HorarioDto> result) {
                if (isAdded() && binding != null) falloRedHorarios = false;
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                // Lo cacheado se queda visible; solo se avisa si no habia nada pintado.
                falloRedHorarios = true;
                if (binding.containerHorarios.getChildCount() == 0) mostrarHorarioSinConexion();
            }
        });
    }

    private void mostrarHorarios(List<HorarioDto> horarios) {
        binding.loHorarios.setVisibility(View.VISIBLE);
        binding.containerHorarios.removeAllViews();
        renderHorarios(horarios);
    }

    /** Sin cache ni red: mensaje honesto en el bloque (antes desaparecia en silencio). */
    private void mostrarHorarioSinConexion() {
        binding.loHorarios.setVisibility(View.VISIBLE);
        binding.containerHorarios.removeAllViews();
        binding.containerHorarios.addView(
                filaHorario(getString(R.string.detalle_taller_horario_sin_conexion)));
    }

    private static List<HorarioDto> horariosDesdeCache(List<HorarioEntity> horarios) {
        List<HorarioDto> activos = new ArrayList<>();
        for (HorarioEntity horario : horarios) {
            if (horario.activo && horario.horaInicio != null && !horario.horaInicio.isEmpty()
                    && horario.horaFin != null && !horario.horaFin.isEmpty()) {
                HorarioDto dto = new HorarioDto();
                dto.diaSemana = horario.diaSemana;
                dto.horaInicio = horario.horaInicio;
                dto.horaFin = horario.horaFin;
                activos.add(dto);
            }
        }
        Collections.sort(activos, (a, b) -> Integer.compare(a.diaSemana, b.diaSemana));
        return activos;
    }

    /** Agrupa dias consecutivos con el mismo rango: "Lunes a Viernes · 8:00 AM – 5:00 PM". */
    private void renderHorarios(List<HorarioDto> horarios) {
        int i = 0;
        while (i < horarios.size()) {
            HorarioDto inicio = horarios.get(i);
            int fin = i;
            while (fin + 1 < horarios.size()
                    && horarios.get(fin + 1).diaSemana == horarios.get(fin).diaSemana + 1
                    && mismoRango(inicio, horarios.get(fin + 1))) {
                fin++;
            }
            String texto = fin > i
                    ? getString(R.string.horario_rango_fmt, dia(inicio.diaSemana),
                    dia(horarios.get(fin).diaSemana),
                    Fechas.formatearHora(inicio.horaInicio), Fechas.formatearHora(inicio.horaFin))
                    : getString(R.string.horario_dia_fmt, dia(inicio.diaSemana),
                    Fechas.formatearHora(inicio.horaInicio), Fechas.formatearHora(inicio.horaFin));
            binding.containerHorarios.addView(filaHorario(texto));
            i = fin + 1;
        }
    }

    private TextView filaHorario(String texto) {
        TextView fila = new TextView(requireContext());
        fila.setText(texto);
        fila.setTextSize(12);
        fila.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
        int pad = (int) (4 * getResources().getDisplayMetrics().density);
        fila.setPadding(0, pad, 0, pad);
        return fila;
    }

    private static boolean mismoRango(HorarioDto a, HorarioDto b) {
        return a.horaInicio.equals(b.horaInicio) && a.horaFin.equals(b.horaFin);
    }

    private String dia(int diaSemana) {
        int[] ids = {R.string.cat_dia_1, R.string.cat_dia_2, R.string.cat_dia_3,
                R.string.cat_dia_4, R.string.cat_dia_5, R.string.cat_dia_6, R.string.cat_dia_7};
        return diaSemana >= 1 && diaSemana <= ids.length
                ? getString(ids[diaSemana - 1]) : "—";
    }

    private void addServicio(LinearLayout container, Servicio s, String tallerId) {
        View item = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_servicio, container, false);
        TextView tvNombre = item.findViewById(R.id.tv_servicio_nombre);
        TextView tvMeta = item.findViewById(R.id.tv_servicio_meta);
        TextView tvPrecio = item.findViewById(R.id.tv_servicio_precio);
        ImageView ivFoto = item.findViewById(R.id.iv_servicio);
        View chevron = item.findViewById(R.id.iv_servicio_chevron);

        tvNombre.setText(s.nombre);
        tvMeta.setText(String.format("~%d min", s.duracion));
        tvPrecio.setText(String.format("$%.2f", s.precio));
        chevron.setVisibility(View.VISIBLE);
        // El tint del layout es para el icono de respaldo; una foto real no se tiñe.
        ivFoto.setImageTintList(null);
        ImagenRemota.cargar(ivFoto, CloudinaryUrls.paraLista(s.fotoUrl), R.drawable.ic_oil_barrel);

        item.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("tallerId", tallerId);
            args.putString("servicioId", s.id);
            Navigation.findNavController(v)
                    .navigate(R.id.action_detalleTallerFragment_to_reservaPaso1Fragment, args);
        });
        container.addView(item);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
