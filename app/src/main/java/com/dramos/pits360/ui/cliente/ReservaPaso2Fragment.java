package com.dramos.pits360.ui.cliente;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.DisponibilidadRepositoryImpl;
import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.HorarioEntity;
import com.dramos.pits360.databinding.FragmentReservaPaso2Binding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.model.Slot;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.cliente.viewmodel.ReservaViewModel;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Blueprint C7b (pits360-v2-space/figma/html/screens/02-cliente/c7b-reserva-paso2.html).
 */
public class ReservaPaso2Fragment extends Fragment {

    private FragmentReservaPaso2Binding binding;
    private ReservaViewModel viewModel;
    private CalendarAdapter calendarAdapter;

    /** Mes que se esta pintando; arranca en el mes de la fecha ya elegida. */
    private final Calendar mesVisible = Calendar.getInstance();

    /** Fecha cuyos slots ya se pidieron (evita repetir la carga de la misma fecha). */
    private String slotsFechaPedida;
    private boolean slotsConError;
    private boolean autoseleccionHecha;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReservaPaso2Binding.inflate(inflater, container, false);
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

        Calendar fecha = viewModel.getSelectedFecha();
        if (fecha != null) {
            mesVisible.set(Calendar.YEAR, fecha.get(Calendar.YEAR));
            mesVisible.set(Calendar.MONTH, fecha.get(Calendar.MONTH));
            mesVisible.set(Calendar.DAY_OF_MONTH, 1);
        }

        binding.btnMesAnterior.setOnClickListener(v -> {
            mesVisible.add(Calendar.MONTH, -1);
            mesVisible.set(Calendar.DAY_OF_MONTH, 1);
            pintarCalendario();
        });
        binding.btnMesSiguiente.setOnClickListener(v -> {
            mesVisible.add(Calendar.MONTH, 1);
            mesVisible.set(Calendar.DAY_OF_MONTH, 1);
            pintarCalendario();
        });

        pintarCabeceraDias();
        pintarCalendario();
        // Paso 2 entra con fecha elegida (hoy por defecto): los horarios cargan solos.
        cargarSlots();
        pintarResumenVehiculo();
        pintarTaller();

        // Blueprint C7b: el TOTAL ESTIMADO viene del paso 1 (ya no es $0.00).
        binding.tvTotal.setText(String.format("$%.2f", viewModel.getTotal()));

        // Blueprint 416:3183 "Cambiar" -> vuelve al paso 1.
        binding.btnCambiar.setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        binding.btnSiguiente.setOnClickListener(v -> {
            if (viewModel.getSelectedHora() == null) {
                Snackbar.make(binding.getRoot(), R.string.reserva_elige_slot,
                        Snackbar.LENGTH_SHORT).show();
                return;
            }
            Bundle args = new Bundle();
            args.putString("tallerId", viewModel.getTallerId());
            args.putString("servicioId", viewModel.getServicioId());
            args.putString("vehiculoId", viewModel.getSelectedVehiculo() != null
                    ? viewModel.getSelectedVehiculo().id : null);
            args.putString("fecha", viewModel.getSelectedFechaIso());
            args.putString("hora", viewModel.getSelectedHora());
            Navigation.findNavController(v)
                    .navigate(R.id.action_reservaPaso2Fragment_to_reservaPaso3Fragment, args);
        });
    }

    private void leerArgs() {
        Bundle args = getArguments();
        if (args == null) {
            viewModel.asegurarServicio();
            return;
        }
        viewModel.setDestino(args.getString("tallerId"), args.getString("servicioId"));
        viewModel.setVehiculoId(args.getString("vehiculoId"));
        viewModel.setSelectedFechaIso(args.getString("fecha"));
        if (args.getString("hora") != null) {
            viewModel.setSelectedHora(args.getString("hora"));
        }
        viewModel.asegurarServicio();
    }

    /** Blueprint I416:3186;237:2345: cabecera "L M M J V S D". */
    private void pintarCabeceraDias() {
        binding.loDiasSemana.removeAllViews();
        for (String dia : ReservaViewModel.diasCabecera()) {
            TextView tv = new TextView(requireContext());
            tv.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tv.setGravity(android.view.Gravity.CENTER);
            tv.setText(dia);
            tv.setTextSize(11f);
            tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            binding.loDiasSemana.addView(tv);
        }
    }

    private void pintarCalendario() {
        binding.tvMes.setText(ReservaViewModel.nombreMes(mesVisible.get(Calendar.MONTH))
                + " " + mesVisible.get(Calendar.YEAR));

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, mesVisible.get(Calendar.YEAR));
        cal.set(Calendar.MONTH, mesVisible.get(Calendar.MONTH));
        cal.set(Calendar.DAY_OF_MONTH, 1);

        // Cabecera L M M J V S D (lunes primero): DAY_OF_WEEK va DOM=1..SAB=7,
        // el offset lunes-primero es (DOW + 5) % 7 (DOW-1 desplazaba todo 1 casilla).
        int primerDiaSemana = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int diasEnMes = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        List<Integer> dias = new ArrayList<>();
        for (int i = 0; i < primerDiaSemana; i++) dias.add(0);
        for (int d = 1; d <= diasEnMes; d++) dias.add(d);
        while (dias.size() % 7 != 0) dias.add(0);

        if (calendarAdapter == null) {
            calendarAdapter = new CalendarAdapter();
            binding.rvCalendario.setLayoutManager(new GridLayoutManager(requireContext(), 7));
            binding.rvCalendario.setAdapter(calendarAdapter);
        }
        calendarAdapter.setAnio(mesVisible.get(Calendar.YEAR));
        calendarAdapter.setMes(mesVisible.get(Calendar.MONTH));
        calendarAdapter.setDias(dias, dia -> seleccionarDia(dia));

        // Cambiar de mes NO pisa la fecha ya elegida: solo se autoselecciona si aun
        // no hay ninguna. Con fecha elegida se marca el dia si cae en este mes.
        Calendar elegida = viewModel.getSelectedFecha();
        if (elegida == null) {
            Calendar hoy = Calendar.getInstance();
            if (hoy.get(Calendar.YEAR) == mesVisible.get(Calendar.YEAR)
                    && hoy.get(Calendar.MONTH) == mesVisible.get(Calendar.MONTH)) {
                autoseleccionarDia();
            } else {
                seleccionarDia(1);
            }
            return;
        }
        boolean mismoMes = elegida.get(Calendar.YEAR) == mesVisible.get(Calendar.YEAR)
                && elegida.get(Calendar.MONTH) == mesVisible.get(Calendar.MONTH);
        calendarAdapter.setSelectedDia(mismoMes ? elegida.get(Calendar.DAY_OF_MONTH) : -1);
        calendarAdapter.notifyDataSetChanged();
    }

    /**
     * Fecha por defecto al entrar: hoy si no es pasado y el taller abre; si no,
     * el siguiente dia abierto del mismo mes (sin cache de horarios: hoy).
     */
    private void autoseleccionarDia() {
        if (autoseleccionHecha) return;
        autoseleccionHecha = true;
        Calendar hoy = Calendar.getInstance();
        String tallerId = viewModel.getTallerId();
        if (tallerId == null) {
            seleccionarDia(hoy.get(Calendar.DAY_OF_MONTH));
            return;
        }
        mostrarCargando(true);
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        db.getQueryExecutor().execute(() -> {
            List<HorarioEntity> horarios;
            try {
                horarios = db.horarioDao().getByTaller(tallerId);
            } catch (Exception e) {
                horarios = null;
            }
            int dia = primerDiaAbierto(horarios, hoy);
            View root = binding.getRoot();
            root.post(() -> {
                if (!isAdded() || binding == null) return;
                seleccionarDia(dia);
            });
        });
    }

    /** Hoy si el taller abre; si no, el siguiente dia abierto del mes; sin cache: hoy. */
    private static int primerDiaAbierto(List<HorarioEntity> horarios, Calendar hoy) {
        int diaHoy = hoy.get(Calendar.DAY_OF_MONTH);
        if (horarios == null || horarios.isEmpty()) return diaHoy;
        int ultimo = hoy.getActualMaximum(Calendar.DAY_OF_MONTH);
        Calendar dia = (Calendar) hoy.clone();
        for (int d = diaHoy; d <= ultimo; d++) {
            dia.set(Calendar.DAY_OF_MONTH, d);
            // La API usa 1=Lunes..7=Domingo; Calendar: 1=Domingo..7=Sabado.
            int dow = dia.get(Calendar.DAY_OF_WEEK);
            int diaApi = dow == Calendar.SUNDAY ? 7 : dow - 1;
            for (HorarioEntity horario : horarios) {
                if (horario.activo && horario.diaSemana == diaApi) return d;
            }
        }
        return diaHoy;
    }

    private void seleccionarDia(int dia) {
        Calendar hoy = Calendar.getInstance();
        if (!diaHabilitado(calendarAdapter.getAnio(), calendarAdapter.getMes(), dia, hoy)) {
            return; // El pasado no se reserva: ni por click ni por autoseleccion.
        }
        Calendar sel = Calendar.getInstance();
        sel.set(Calendar.YEAR, calendarAdapter.getAnio());
        sel.set(Calendar.MONTH, calendarAdapter.getMes());
        sel.set(Calendar.DAY_OF_MONTH, dia);
        String antes = viewModel.getSelectedFechaIso();
        // Fuente unica de la fecha: el paso 3 formatea desde aqui.
        viewModel.setSelectedFecha(sel);
        if (antes == null || !antes.equals(viewModel.getSelectedFechaIso())) {
            viewModel.setSelectedHora(null);
        }
        binding.tvFechaSeleccionada.setText(viewModel.getSelectedFechaLarga());
        calendarAdapter.setSelectedDia(dia);
        calendarAdapter.notifyDataSetChanged();
        cargarSlots();
    }

    /** Blueprint 416:3169: resumen del vehiculo + servicio + precio + "Cambiar". */
    private void pintarResumenVehiculo() {
        Vehiculo v = viewModel.getSelectedVehiculo();
        binding.tvResVehiculo.setText(v != null
                ? v.marca + " " + v.modelo + " " + v.anio : "");
        binding.tvResPlaca.setText(v != null ? v.placa : "");
        Servicio servicio = viewModel.getSelectedServicio();
        binding.tvResServicio.setText(servicio != null ? servicio.nombre : "");
        binding.tvResPrecio.setText(String.format("$%.2f", viewModel.getTotal()));
        // Si la API no trae duracion (>0), queda el "~45 min" de respaldo del layout.
        if (servicio != null && servicio.duracion > 0) {
            binding.tvResDuracion.setText(getString(R.string.reserva_duracion_fmt, servicio.duracion));
        }
    }

    /** El taller sale de la reserva; si aun no llega, la fila se oculta. */
    private void pintarTaller() {
        binding.loTallerNav.setVisibility(View.GONE);
        viewModel.loadTaller(new Callback<Taller>() {
            @Override
            public void onSuccess(Taller taller) {
                if (!isAdded() || binding == null || taller.nombre == null) return;
                binding.tvTallerNombre.setText(taller.nombre);
                binding.loTallerNav.setVisibility(View.VISIBLE);
                binding.tvHorariosSub.setText(getString(R.string.reserva_horarios_sub,
                        taller.nombre));
                binding.tvHorariosSub.setVisibility(View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                // Sin taller no hay nombre que pintar: el bloque queda oculto.
            }
        });
    }

    /** Slots reales del taller para la fecha elegida; los llenos van deshabilitados. */
    private void cargarSlots() {
        String iso = viewModel.getSelectedFechaIso();
        if (iso == null) return;
        // Misma fecha ya pedida (o en vuelo): no se repite la consulta.
        if (iso.equals(slotsFechaPedida) && !slotsConError) return;
        slotsFechaPedida = iso;
        slotsConError = false;
        binding.loSlots.removeAllViews();
        binding.tvSinSlots.setVisibility(View.GONE);
        mostrarCargando(true);
        viewModel.loadDisponibilidad(new Callback<List<Slot>>() {
            @Override
            public void onSuccess(List<Slot> slots) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                if (slots.isEmpty()) {
                    pintarSinSlots();
                    return;
                }
                pintarSlots(slots);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                slotsConError = true;
                if (DisponibilidadRepositoryImpl.SIN_CONEXION.equals(message)) {
                    binding.tvSinSlots.setText(R.string.reserva_sin_conexion);
                } else {
                    binding.tvSinSlots.setText(message != null ? message
                            : getString(R.string.reserva_sin_slots));
                }
                binding.tvSinSlots.setVisibility(View.VISIBLE);
            }
        });
    }

    private void mostrarCargando(boolean cargando) {
        if (binding == null) return;
        binding.progressHorarios.setVisibility(cargando ? View.VISIBLE : View.GONE);
    }

    /** Sync de relleno de cache: el mensaje ya se decidio sin esperarlo. */
    private static final Callback<List<HorarioDto>> SIN_EFECTO =
            new Callback<List<HorarioDto>>() {
                @Override
                public void onSuccess(List<HorarioDto> result) { }

                @Override
                public void onError(String message) { }
            };

    /**
     * Sin slots: si el taller no abre ese dia, decirlo. Antes todo se leia como
     * "sin conexion" aunque el problema fuera el dia elegido.
     */
    private void pintarSinSlots() {
        Calendar fecha = viewModel.getSelectedFecha();
        String tallerId = viewModel.getTallerId();
        View root = binding.getRoot();
        if (fecha == null || tallerId == null) {
            mostrarSinSlots(R.string.reserva_sin_slots);
            return;
        }
        // La API usa 1=Lunes..7=Domingo; Calendar: 1=Domingo..7=Sabado.
        int dow = fecha.get(Calendar.DAY_OF_WEEK);
        int diaApi = dow == Calendar.SUNDAY ? 7 : dow - 1;
        AppDatabase db = AppDatabase.getInstance(requireContext().getApplicationContext());
        Context appContext = requireContext().getApplicationContext();
        db.getQueryExecutor().execute(() -> {
            List<HorarioEntity> horarios = db.horarioDao().getByTaller(tallerId);
            boolean abre = false;
            for (HorarioEntity horario : horarios) {
                if (horario.activo && horario.diaSemana == diaApi) {
                    abre = true;
                    break;
                }
            }
            // Cache vacia (primera visita): no se puede afirmar que el taller cierre;
            // se pide el horario a la API para la proxima vez.
            if (horarios.isEmpty()) {
                new AdminCatalogoRepositoryImpl(appContext)
                        .listarHorarios(tallerId, SIN_EFECTO);
            }
            int texto = abre || horarios.isEmpty()
                    ? R.string.reserva_sin_slots : R.string.reserva_taller_cerrado;
            root.post(() -> mostrarSinSlots(texto));
        });
    }

    private void mostrarSinSlots(int texto) {
        if (!isAdded() || binding == null) return;
        binding.tvSinSlots.setText(texto);
        binding.tvSinSlots.setVisibility(View.VISIBLE);
    }

    private void pintarSlots(List<Slot> slots) {
        for (int i = 0; i < slots.size(); i += 2) {
            LinearLayout fila = new LinearLayout(requireContext());
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.addView(crearSlot(slots.get(i)));
            if (i + 1 < slots.size()) {
                fila.addView(crearSlot(slots.get(i + 1)));
            } else {
                View hueco = new View(requireContext());
                hueco.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
                fila.addView(hueco);
            }
            binding.loSlots.addView(fila);
        }
    }

    private View crearSlot(Slot slot) {
        View row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_slot, binding.loSlots, false);
        TextView tvHora = row.findViewById(R.id.tv_hora);
        TextView tvEstado = row.findViewById(R.id.tv_estado);
        boolean disponible = slot.disponible;
        boolean seleccionado = disponible && slot.hora != null
                && slot.hora.equals(viewModel.getSelectedHora());

        tvHora.setText(ReservaViewModel.horaVisible(slot.hora));
        row.setSelected(seleccionado);
        if (!disponible) {
            // TimeSlot =Full: el glifo `check` se sustituye por la etiqueta "Lleno".
            tvEstado.setText(R.string.reserva_slot_lleno);
            tvEstado.setTextSize(10f);
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            row.setEnabled(false);
            row.setAlpha(0.5f);
            row.setBackgroundResource(R.drawable.bg_card);
        } else {
            tvEstado.setText(seleccionado ? "✓" : "•");
            tvEstado.setTextColor(ContextCompat.getColor(requireContext(),
                    seleccionado ? R.color.text_on_action : R.color.status_success_emerald));
        }
        // El texto de la casilla cambia de color con el relleno: action_primary si esta
        // seleccionada, text_primary si no (asi se ve el "Selected" del blueprint).
        tvHora.setTextColor(ContextCompat.getColor(requireContext(),
                seleccionado ? R.color.text_on_action : R.color.text_primary));

        if (disponible) {
            row.setOnClickListener(v -> {
                viewModel.setSelectedHora(slot.hora);
                marcarSlot(slot.hora);
            });
        }
        return row;
    }

    private void marcarSlot(String hora) {
        String visible = ReservaViewModel.horaVisible(hora);
        for (int f = 0; f < binding.loSlots.getChildCount(); f++) {
            LinearLayout fila = (LinearLayout) binding.loSlots.getChildAt(f);
            for (int c = 0; c < fila.getChildCount(); c++) {
                View slot = fila.getChildAt(c);
                if (!slot.isEnabled()) continue;
                TextView tvHora = slot.findViewById(R.id.tv_hora);
                TextView tvEstado = slot.findViewById(R.id.tv_estado);
                if (tvHora == null) continue;
                boolean on = tvHora.getText().toString().equals(visible);
                slot.setSelected(on);
                tvHora.setTextColor(ContextCompat.getColor(requireContext(),
                        on ? R.color.text_on_action : R.color.text_primary));
                tvEstado.setText(on ? "✓" : "•");
                tvEstado.setTextColor(ContextCompat.getColor(requireContext(),
                        on ? R.color.text_on_action : R.color.status_success_emerald));
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /**
     * Un dia es elegible desde hoy en adelante. El pasado se pinta atenuado y sin
     * click, asi la fecha que se confirma nunca cae antes de hoy.
     */
    static boolean diaHabilitado(int anio, int mes0, int dia, Calendar hoy) {
        Calendar diaCal = Calendar.getInstance();
        diaCal.clear();
        diaCal.set(anio, mes0, dia);
        Calendar minimo = (Calendar) hoy.clone();
        minimo.set(Calendar.HOUR_OF_DAY, 0);
        minimo.set(Calendar.MINUTE, 0);
        minimo.set(Calendar.SECOND, 0);
        minimo.set(Calendar.MILLISECOND, 0);
        return !diaCal.before(minimo);
    }

    // --- Calendar Adapter ---
    private static class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.DiaViewHolder> {

        public interface OnDiaClickListener {
            void onDiaClick(int dia);
        }

        private final List<Integer> dias = new ArrayList<>();
        private OnDiaClickListener listener;
        private int anio;
        private int mes;
        private int selectedDia = -1;

        void setAnio(int anio) { this.anio = anio; }

        void setMes(int mes) { this.mes = mes; }

        int getAnio() { return anio; }

        int getMes() { return mes; }

        void setDias(List<Integer> dias, OnDiaClickListener listener) {
            this.dias.clear();
            this.dias.addAll(dias);
            this.listener = listener;
            this.selectedDia = -1;
            notifyDataSetChanged();
        }

        void setSelectedDia(int dia) { this.selectedDia = dia; }

        @NonNull
        @Override
        public DiaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_celda_calendario, parent, false);
            return new DiaViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull DiaViewHolder holder, int position) {
            int dia = dias.get(position);
            android.content.Context ctx = holder.itemView.getContext();
            if (dia == 0) {
                holder.tvDia.setText("");
                holder.tvDia.setOnClickListener(null);
                holder.tvDia.setBackground(null);
            } else {
                holder.tvDia.setText(String.valueOf(dia));
                boolean habilitado = ReservaPaso2Fragment.diaHabilitado(anio, mes, dia,
                        Calendar.getInstance());
                if (!habilitado) {
                    // Dia pasado: sin disco de seleccion y sin click.
                    holder.tvDia.setAlpha(0.35f);
                    holder.tvDia.setBackground(null);
                    holder.tvDia.setTextColor(ctx.getColor(R.color.text_muted));
                    holder.tvDia.setTypeface(holder.tvDia.getTypeface(), Typeface.NORMAL);
                    holder.tvDia.setOnClickListener(null);
                    return;
                }
                holder.tvDia.setAlpha(1f);
                boolean sel = dia == selectedDia;
                // Blueprint I416:3186;237:2393: el dia elegido es un disco 32x32 de
                // --color/status/warning; los demas, solo el numero en text/muted.
                holder.tvDia.setBackgroundResource(sel ? R.drawable.bg_dia_calendario : 0);
                holder.tvDia.setTextColor(ctx.getColor(
                        sel ? R.color.text_primary : R.color.text_muted));
                holder.tvDia.setTypeface(holder.tvDia.getTypeface(),
                        sel ? Typeface.BOLD : Typeface.NORMAL);
                final int diaFinal = dia;
                holder.tvDia.setOnClickListener(v -> {
                    if (listener != null) listener.onDiaClick(diaFinal);
                });
            }
        }

        @Override
        public int getItemCount() {
            return dias.size();
        }

        static class DiaViewHolder extends RecyclerView.ViewHolder {
            final TextView tvDia;

            DiaViewHolder(@NonNull View itemView) {
                super(itemView);
                tvDia = itemView.findViewById(R.id.tv_dia);
            }
        }
    }
}
