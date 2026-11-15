package com.dramos.pits360.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.model.Cita;
import java.util.ArrayList;
import java.util.List;

public class CitaAdminAdapter extends RecyclerView.Adapter<CitaAdminAdapter.CitaViewHolder> {

    private final List<Cita> citas = new ArrayList<>();

    public void setCitas(List<Cita> citas) {
        this.citas.clear();
        this.citas.addAll(citas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CitaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cita_admin, parent, false);
        return new CitaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CitaViewHolder holder, int position) {
        Cita c = citas.get(position);
        holder.tvHora.setText(c.hora);
        // ListItem/CitaAdmin del blueprint D1 (d1:399-484):
        // fila 1 = cliente + matricula, fila 2 = vehiculo + servicio, fila 3 = estado + ubicacion.
        holder.tvCliente.setText(c.cliente != null ? c.cliente
                : (c.usuarioId != null ? c.usuarioId : ""));
        holder.tvPlaca.setText(c.vehiculo != null ? c.vehiculo.placa : "");
        if (c.vehiculo != null) {
            holder.tvVehiculo.setText(c.vehiculo.marca + " " + c.vehiculo.modelo);
        }
        holder.tvServicio.setText(c.servicio != null ? c.servicio : "");
        holder.tvEstado.setText(c.estado);
        holder.tvBahia.setText(c.bahia != null ? c.bahia : "");

        // Relleno medido del pastillo de estado (d1:234-237): la primera fila usa
        // status/warning-bg y las otras dos bg/app. El texto va siempre en text/primary.
        int bgColor = "En Rampa".equals(c.estado) ? R.color.status_warning_bg : R.color.bg_app;
        holder.tvEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                holder.itemView.getContext(), bgColor));
    }

    @Override
    public int getItemCount() {
        return citas.size();
    }

    static class CitaViewHolder extends RecyclerView.ViewHolder {
        final TextView tvHora;
        final TextView tvCliente;
        final TextView tvPlaca;
        final TextView tvVehiculo;
        final TextView tvServicio;
        final TextView tvEstado;
        final TextView tvBahia;

        CitaViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHora = itemView.findViewById(R.id.tv_hora);
            tvCliente = itemView.findViewById(R.id.tv_cliente);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvVehiculo = itemView.findViewById(R.id.tv_vehiculo);
            tvServicio = itemView.findViewById(R.id.tv_servicio);
            tvEstado = itemView.findViewById(R.id.tv_estado);
            tvBahia = itemView.findViewById(R.id.tv_bahia);
        }
    }
}
