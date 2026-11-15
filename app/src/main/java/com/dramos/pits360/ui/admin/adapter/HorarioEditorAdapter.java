package com.dramos.pits360.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.dramos.pits360.data.api.dto.HorarioDto;
import com.dramos.pits360.databinding.ItemHorarioEditorBinding;

import java.util.ArrayList;
import java.util.List;

/** 7 filas Lunes..Domingo. Edita horas y activo sobre los mismos DTO que se guardan. */
public class HorarioEditorAdapter extends RecyclerView.Adapter<HorarioEditorAdapter.VH> {

    public interface OnEditarHora {
        void onEditar(HorarioDto horario, boolean inicio);
    }

    private final List<HorarioDto> horarios = new ArrayList<>();
    private final String[] dias;
    private OnEditarHora listener;

    public HorarioEditorAdapter(String[] dias) {
        this.dias = dias;
    }

    public void setHorarios(List<HorarioDto> datos) {
        horarios.clear();
        for (HorarioDto dto : datos) {
            dto.horaInicio = hhmm(dto.horaInicio);
            dto.horaFin = hhmm(dto.horaFin);
            horarios.add(dto);
        }
        notifyDataSetChanged();
    }

    /** La API manda HH:mm:ss; la fila solo muestra HH:mm. */
    private static String hhmm(String valor) {
        return valor != null && valor.length() > 5 ? valor.substring(0, 5) : valor;
    }

    public void setListener(OnEditarHora listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemHorarioEditorBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        HorarioDto horario = horarios.get(position);
        holder.binding.tvDia.setText(dias[position]);
        holder.binding.btnInicio.setText(horario.horaInicio);
        holder.binding.btnFin.setText(horario.horaFin);
        holder.binding.swActivo.setOnCheckedChangeListener(null);
        holder.binding.swActivo.setChecked(horario.activo);
        holder.binding.swActivo.setOnCheckedChangeListener(
                (button, checked) -> horario.activo = checked);
        holder.binding.btnInicio.setOnClickListener(v -> {
            if (listener != null) listener.onEditar(horario, true);
        });
        holder.binding.btnFin.setOnClickListener(v -> {
            if (listener != null) listener.onEditar(horario, false);
        });
    }

    @Override
    public int getItemCount() {
        return horarios.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final ItemHorarioEditorBinding binding;

        VH(ItemHorarioEditorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
