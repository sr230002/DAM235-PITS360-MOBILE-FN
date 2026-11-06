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

import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.databinding.FragmentHorarioTallerBinding;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.admin.adapter.HorarioEditorAdapter;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Editor semanal: 7 filas, siempre guarda el lote completo de dias activos. */
public class HorarioTallerFragment extends Fragment {

    private static final String ARG_TALLER_ID = "tallerId";

    /** Indice 0 = Lunes; diaSemana de la API = indice + 1. */
    private static final int DIAS = 7;

    private FragmentHorarioTallerBinding binding;
    private AdminCatalogoRepository adminRepository;
    private HorarioEditorAdapter adapter;
    private final List<HorarioDto> horarios = new ArrayList<>();
    private String tallerId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHorarioTallerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext());
        tallerId = getArguments() != null ? getArguments().getString(ARG_TALLER_ID) : null;

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Solo sembrar en la primera vista: al volver del back stack la lista ya esta completa.
        if (horarios.isEmpty()) {
            for (int i = 0; i < DIAS; i++) {
                HorarioDto horario = new HorarioDto();
                horario.diaSemana = i + 1;
                horario.horaInicio = "08:00";
                horario.horaFin = i == 5 ? "12:00" : "17:00";
                horario.activo = false;
                horarios.add(horario);
            }
        }

        adapter = new HorarioEditorAdapter(dias());
        adapter.setListener(this::elegirHora);
        binding.recyclerHorarios.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerHorarios.setAdapter(adapter);
        adapter.setHorarios(horarios);

        binding.btnGuardar.setOnClickListener(v -> guardar());
        cargarHorarios();
    }

    private String[] dias() {
        return new String[]{
                getString(R.string.cat_dia_1), getString(R.string.cat_dia_2),
                getString(R.string.cat_dia_3), getString(R.string.cat_dia_4),
                getString(R.string.cat_dia_5), getString(R.string.cat_dia_6),
                getString(R.string.cat_dia_7)};
    }

    private void cargarHorarios() {
        binding.progress.setVisibility(View.VISIBLE);
        adminRepository.listarHorarios(tallerId, new Callback<List<HorarioDto>>() {
            @Override
            public void onSuccess(List<HorarioDto> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                for (HorarioDto dto : result) {
                    if (dto.diaSemana >= 1 && dto.diaSemana <= DIAS) {
                        HorarioDto actual = horarios.get(dto.diaSemana - 1);
                        actual.horaInicio = dto.horaInicio;
                        actual.horaFin = dto.horaFin;
                        actual.activo = dto.activo;
                    }
                }
                adapter.setHorarios(horarios);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                snackbar(message);
            }
        });
    }

    private void elegirHora(HorarioDto horario, boolean inicio) {
        if (!isAdded()) {
            return;
        }
        String valor = inicio ? horario.horaInicio : horario.horaFin;
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTheme(R.style.ThemeOverlay_Pits360_TimePicker)
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(hora(valor, 8))
                .setMinute(minuto(valor))
                .setTitleText(inicio ? R.string.cat_hora_titulo_inicio : R.string.cat_hora_titulo_fin)
                .setPositiveButtonText(R.string.cat_hora_ok)
                .setNegativeButtonText(R.string.cat_hora_cancelar)
                .build();
        picker.addOnPositiveButtonClickListener(v -> {
            String hora = String.format(Locale.US, "%02d:%02d", picker.getHour(), picker.getMinute());
            if (inicio) {
                horario.horaInicio = hora;
            } else {
                horario.horaFin = hora;
            }
            adapter.setHorarios(horarios);
        });
        picker.show(getParentFragmentManager(), "time_picker");
    }

    private void guardar() {
        // Se envia la semana completa: los dias inactivos conservan su rango.
        List<HorarioDto> lote = new ArrayList<>();
        for (HorarioDto horario : horarios) {
            if (horario.activo && minutos(horario.horaFin) <= minutos(horario.horaInicio)) {
                snackbar(getString(R.string.cat_err_horas));
                return;
            }
            HorarioDto dto = new HorarioDto();
            dto.diaSemana = horario.diaSemana;
            dto.horaInicio = horario.horaInicio;
            dto.horaFin = horario.horaFin;
            dto.activo = horario.activo;
            lote.add(dto);
        }

        ocupado(true);
        adminRepository.guardarHorarios(tallerId, lote, new Callback<List<HorarioDto>>() {
            @Override
            public void onSuccess(List<HorarioDto> result) {
                salir(getString(R.string.cat_guardado));
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                ocupado(false);
                snackbar(message);
            }
        });
    }

    private void ocupado(boolean enCurso) {
        if (binding == null) {
            return;
        }
        binding.btnGuardar.setEnabled(!enCurso);
        binding.progress.setVisibility(enCurso ? View.VISIBLE : View.GONE);
    }

    private void salir(String mensaje) {
        if (!isAdded() || binding == null) {
            return;
        }
        ocupado(false);
        snackbar(mensaje);
        Navigation.findNavController(binding.getRoot()).navigateUp();
    }

    private void snackbar(String mensaje) {
        if (!isAdded()) {
            return;
        }
        Snackbar.make(requireActivity().findViewById(android.R.id.content), mensaje,
                Snackbar.LENGTH_SHORT).show();
    }

    private static int hora(String valor, int defecto) {
        try {
            return Integer.parseInt(valor.substring(0, 2));
        } catch (Exception e) {
            return defecto;
        }
    }

    private static int minuto(String valor) {
        try {
            return Integer.parseInt(valor.substring(3, 5));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int minutos(String hhmm) {
        try {
            String[] partes = hhmm.split(":");
            return Integer.parseInt(partes[0]) * 60 + Integer.parseInt(partes[1]);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
