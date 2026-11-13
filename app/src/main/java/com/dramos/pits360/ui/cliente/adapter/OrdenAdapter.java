package com.dramos.pits360.ui.cliente.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.model.Orden;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Card/OrderClient: numero, estado, vehiculo, taller, servicio, fecha y total reales. */
public class OrdenAdapter extends RecyclerView.Adapter<OrdenAdapter.OrdenViewHolder> {

    public interface OnOrdenClickListener {
        void onVerDetalle(Orden orden);
    }

    private final List<Orden> ordenes = new ArrayList<>();
    private OnOrdenClickListener listener;

    public void setOnOrdenClickListener(OnOrdenClickListener listener) {
        this.listener = listener;
    }

    public void setOrdenes(List<Orden> ordenes) {
        this.ordenes.clear();
        this.ordenes.addAll(ordenes);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OrdenViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_orden, parent, false);
        return new OrdenViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrdenViewHolder holder, int position) {
        Orden o = ordenes.get(position);
        android.content.Context c = holder.itemView.getContext();
        String estado = o.estado != null ? o.estado : "";

        holder.tvNumero.setText(o.numero != null ? o.numero : "—");
        holder.tvEstado.setText(estado.isEmpty() ? "—" : estado);
        holder.tvVehiculo.setText(o.vehiculo != null
                ? (o.vehiculo.descripcion != null ? o.vehiculo.descripcion
                : o.vehiculo.marca + " " + o.vehiculo.modelo + " " + o.vehiculo.anio)
                : "—");
        holder.tvPlaca.setText(o.vehiculo != null && o.vehiculo.placa != null
                ? o.vehiculo.placa : "—");
        holder.tvTaller.setText(o.taller != null && o.taller.nombre != null
                ? o.taller.nombre : "");
        holder.tvTaller.setVisibility(o.taller != null && o.taller.nombre != null
                ? View.VISIBLE : View.GONE);
        boolean hayServicio = o.trabajos != null && !o.trabajos.isEmpty();
        holder.tvServicio.setText(hayServicio ? o.trabajos : "");
        holder.tvServicio.setVisibility(hayServicio ? View.VISIBLE : View.GONE);
        holder.tvFecha.setText(o.fecha != null ? o.fecha : "—");
        holder.tvFechaExtra.setVisibility(View.VISIBLE);
        holder.tvFechaExtra.setText(c.getString(R.string.ordenes_total) + " " + total(o));
        holder.ivFechaIcono.setImageResource("RECIBIDA".equals(estado)
                ? R.drawable.ic_calendar_month : R.drawable.ic_schedule);

        boolean listo = "TERMINADA".equals(estado) || "PAGADA".equals(estado)
                || "FINALIZADA".equals(estado);
        boolean cancelada = "CANCELADA".equals(estado);
        boolean enProceso = "EN_PROCESO".equals(estado);

        int textoEstado = listo ? R.color.status_success
                : cancelada ? R.color.status_danger
                : enProceso ? R.color.status_info
                : R.color.status_warning;
        int fondoEstado = listo ? R.color.status_success_bg
                : cancelada ? R.color.status_danger_bg
                : enProceso ? R.color.status_info_bg
                : R.color.status_warning_bg;

        holder.ivEstadoIcono.setVisibility(listo ? View.VISIBLE : View.GONE);
        holder.vEstadoPunto.setVisibility(listo ? View.GONE : View.VISIBLE);
        holder.tvEstado.setTextColor(ContextCompat.getColor(c, textoEstado));
        holder.loEstado.setBackgroundTintList(ContextCompat.getColorStateList(c, fondoEstado));
        holder.vEstadoPunto.setBackgroundTintList(ContextCompat.getColorStateList(c, textoEstado));
        holder.vAcento.setBackgroundTintList(ContextCompat.getColorStateList(c, textoEstado));

        int avance = o.avance != null ? o.avance : 0;
        holder.loAvance.setVisibility(avance > 0 ? View.VISIBLE : View.GONE);
        if (avance > 0) {
            holder.tvAvancePct.setText(c.getString(R.string.ordenes_avance_pct, avance));
            holder.pbAvance.setProgress(avance);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onVerDetalle(o);
        });
    }

    private static String total(Orden o) {
        return String.format(Locale.US, "$%.2f", o.total);
    }

    @Override
    public int getItemCount() {
        return ordenes.size();
    }

    static class OrdenViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNumero;
        final LinearLayout loEstado;
        final View vEstadoPunto;
        final ImageView ivEstadoIcono;
        final TextView tvEstado;
        final TextView tvServicio;
        final TextView tvVehiculo;
        final TextView tvPlaca;
        final TextView tvTaller;
        final ImageView ivFechaIcono;
        final TextView tvFecha;
        final TextView tvFechaExtra;
        final View vAcento;
        final LinearLayout loAvance;
        final TextView tvAvancePct;
        final ProgressBar pbAvance;

        OrdenViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tv_numero);
            loEstado = itemView.findViewById(R.id.lo_estado);
            vEstadoPunto = itemView.findViewById(R.id.v_estado_punto);
            ivEstadoIcono = itemView.findViewById(R.id.iv_estado_icono);
            tvEstado = itemView.findViewById(R.id.tv_estado);
            tvServicio = itemView.findViewById(R.id.tv_servicio);
            tvVehiculo = itemView.findViewById(R.id.tv_vehiculo);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvTaller = itemView.findViewById(R.id.tv_taller);
            ivFechaIcono = itemView.findViewById(R.id.iv_fecha_icono);
            tvFecha = itemView.findViewById(R.id.tv_fecha);
            tvFechaExtra = itemView.findViewById(R.id.tv_fecha_extra);
            vAcento = itemView.findViewById(R.id.v_acento);
            loAvance = itemView.findViewById(R.id.lo_avance);
            tvAvancePct = itemView.findViewById(R.id.tv_avance_pct);
            pbAvance = itemView.findViewById(R.id.pb_avance);
        }
    }
}
