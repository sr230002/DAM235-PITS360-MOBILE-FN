package com.dramos.pits360.ui.cliente.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.ui.common.EstadosCita;
import com.dramos.pits360.ui.common.Fechas;
import java.util.ArrayList;
import java.util.List;

/** Fila de cita del cliente: estado, fecha y hora, servicio, taller y placa. */
public class CitaAdapter extends RecyclerView.Adapter<CitaAdapter.CitaViewHolder> {

    public interface OnCitaClickListener {
        void onCitaClick(Cita cita);
    }

    /** Pide abrir la OT de una cita convertida. */
    public interface OnVerOrdenListener {
        void onVerOrden(Cita cita);
    }

    private final List<Cita> citas = new ArrayList<>();
    private OnCitaClickListener listener;
    private OnVerOrdenListener verOrdenListener;

    public void setOnCitaClickListener(OnCitaClickListener listener) {
        this.listener = listener;
    }

    public void setOnVerOrdenListener(OnVerOrdenListener listener) {
        this.verOrdenListener = listener;
    }

    public void setCitas(List<Cita> citas) {
        this.citas.clear();
        this.citas.addAll(citas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CitaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_mi_cita, parent, false);
        return new CitaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CitaViewHolder holder, int position) {
        Cita cita = citas.get(position);
        Context c = holder.itemView.getContext();
        String estado = cita.estado != null ? cita.estado : "";
        // El chip va con el estado de la orden cuando la cita ya se convirtio.
        String estadoVisual = "CONVERTIDA".equals(estado) && cita.estadoOrden != null
                && !cita.estadoOrden.trim().isEmpty() ? cita.estadoOrden : estado;

        holder.tvEstado.setText(EstadosCita.etiqueta(c, cita));
        holder.tvFecha.setText(c.getString(R.string.citas_fecha_hora_fmt,
                Fechas.formatearFecha(cita.fecha), Fechas.formatearHora(cita.hora)));
        holder.tvServicio.setText(cita.servicio != null && !cita.servicio.isEmpty()
                ? cita.servicio : "—");
        holder.tvTaller.setText(cita.taller != null && cita.taller.nombre != null
                ? cita.taller.nombre : "");
        holder.tvPlaca.setText(cita.vehiculo != null && cita.vehiculo.placa != null
                ? cita.vehiculo.placa : "—");

        boolean terminada = "CONVERTIDA".equals(estadoVisual) || "TERMINADA".equals(estadoVisual)
                || "PAGADA".equals(estadoVisual) || "FINALIZADA".equals(estadoVisual);
        boolean rechazada = "CANCELADA".equals(estadoVisual) || "RECHAZADA".equals(estadoVisual);
        boolean confirmada = "CONFIRMADA".equals(estadoVisual) || "ASIGNADA".equals(estadoVisual)
                || "EN_PROCESO".equals(estadoVisual) || "RECIBIDA".equals(estadoVisual);

        int texto = rechazada ? R.color.status_danger
                : terminada ? R.color.status_success
                : confirmada ? R.color.status_info
                : R.color.status_warning;
        int fondo = rechazada ? R.color.status_danger_bg
                : terminada ? R.color.status_success_bg
                : confirmada ? R.color.status_info_bg
                : R.color.status_warning_bg;

        holder.tvEstado.setTextColor(ContextCompat.getColor(c, texto));
        holder.loEstado.setBackgroundTintList(ContextCompat.getColorStateList(c, fondo));
        holder.vEstadoPunto.setBackgroundTintList(ContextCompat.getColorStateList(c, texto));
        holder.vAcento.setBackgroundTintList(ContextCompat.getColorStateList(c, texto));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onCitaClick(cita);
        });

        boolean verOrden = "CONVERTIDA".equals(estado) && cita.ordenId != null
                && !cita.ordenId.trim().isEmpty();
        holder.tvVerOrden.setVisibility(verOrden ? View.VISIBLE : View.GONE);
        holder.tvVerOrden.setOnClickListener(verOrden
                ? v -> {
                    if (verOrdenListener != null) verOrdenListener.onVerOrden(cita);
                }
                : null);
    }

    @Override
    public int getItemCount() {
        return citas.size();
    }

    static class CitaViewHolder extends RecyclerView.ViewHolder {
        final View vAcento;
        final View vEstadoPunto;
        final View loEstado;
        final TextView tvEstado;
        final TextView tvFecha;
        final TextView tvServicio;
        final TextView tvTaller;
        final TextView tvPlaca;
        final TextView tvVerOrden;

        CitaViewHolder(@NonNull View itemView) {
            super(itemView);
            vAcento = itemView.findViewById(R.id.v_acento);
            vEstadoPunto = itemView.findViewById(R.id.v_estado_punto);
            loEstado = itemView.findViewById(R.id.lo_estado);
            tvEstado = itemView.findViewById(R.id.tv_estado);
            tvFecha = itemView.findViewById(R.id.tv_fecha);
            tvServicio = itemView.findViewById(R.id.tv_servicio);
            tvTaller = itemView.findViewById(R.id.tv_taller);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvVerOrden = itemView.findViewById(R.id.tv_ver_orden);
        }
    }
}
