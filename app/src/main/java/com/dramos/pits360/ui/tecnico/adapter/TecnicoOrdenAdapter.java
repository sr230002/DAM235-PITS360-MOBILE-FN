package com.dramos.pits360.ui.tecnico.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.model.Orden;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;

/** Fila de D3 tecnico: numero, estado, vehiculo, taller, fecha y avance reales. */
public class TecnicoOrdenAdapter extends RecyclerView.Adapter<TecnicoOrdenAdapter.OrdenViewHolder> {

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
                .inflate(R.layout.item_orden_tecnico, parent, false);
        return new OrdenViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrdenViewHolder holder, int position) {
        Orden o = ordenes.get(position);
        android.content.Context c = holder.itemView.getContext();

        holder.tvNumero.setText(o.numero != null ? o.numero : "—");

        String estado = o.estado != null ? o.estado : "";
        int estadoBg;
        int estadoTxtColor;
        boolean enProceso = "EN_PROCESO".equals(estado);
        if ("TERMINADA".equals(estado) || "PAGADA".equals(estado) || "FINALIZADA".equals(estado)) {
            estadoBg = R.color.status_success_bg;
            estadoTxtColor = R.color.text_success_strong;
        } else if ("CANCELADA".equals(estado)) {
            estadoBg = R.color.status_danger_bg;
            estadoTxtColor = R.color.status_danger;
        } else if (enProceso) {
            estadoBg = R.color.action_subtle;
            estadoTxtColor = R.color.text_primary;
        } else {
            estadoBg = R.color.status_info_bg;
            estadoTxtColor = R.color.text_info;
        }
        holder.estadoPill.setBackgroundTintList(ContextCompat.getColorStateList(c, estadoBg));
        holder.estadoTxt.setText(estado.isEmpty() ? "—" : estado);
        holder.estadoTxt.setTextColor(ContextCompat.getColor(c, estadoTxtColor));
        if (enProceso) {
            holder.estadoIcon.setBackgroundResource(R.drawable.bg_dot);
            holder.estadoIcon.setBackgroundTintList(ContextCompat.getColorStateList(
                    c, R.color.action_primary));
            holder.estadoIcon.setPadding(0, 0, 0, 0);
        } else {
            holder.estadoIcon.setBackgroundResource(R.drawable.ic_schedule);
            holder.estadoIcon.setBackgroundTintList(null);
            int pad = (int) (3 * holder.itemView.getResources().getDisplayMetrics().density);
            holder.estadoIcon.setPadding(pad, pad, pad, pad);
        }

        // Sin dato de prioridad en la API.
        holder.prioChip.setVisibility(View.GONE);

        if (o.vehiculo != null) {
            holder.tvVehiculo.setText(o.vehiculo.descripcion != null ? o.vehiculo.descripcion
                    : (o.vehiculo.marca + " " + o.vehiculo.modelo + " " + o.vehiculo.anio));
            holder.tvPlaca.setText(o.vehiculo.placa);
        } else {
            holder.tvVehiculo.setText("—");
            holder.tvPlaca.setText("—");
        }

        boolean hayServicio = o.trabajos != null && !o.trabajos.isEmpty();
        holder.tvServicio.setText(hayServicio ? o.trabajos : "");
        holder.tvServicio.setVisibility(hayServicio ? View.VISIBLE : View.GONE);
        holder.stripDatos.setVisibility(View.VISIBLE);
        boolean hayTaller = o.taller != null && o.taller.nombre != null;
        holder.tvUbicacion.setText(hayTaller ? o.taller.nombre : "");
        holder.tvUbicacion.setVisibility(hayTaller ? View.VISIBLE : View.GONE);
        holder.tvIngreso.setText(o.fecha != null ? o.fecha : "—");
        holder.tvTiempoEst.setVisibility(View.GONE);

        int avance = o.avance != null ? o.avance : 0;
        if (avance > 0) {
            holder.blockProgreso.setVisibility(View.VISIBLE);
            holder.tvProgresoPct.setText(avance + "%");
            LinearLayout.LayoutParams fill = (LinearLayout.LayoutParams) holder.progressFill.getLayoutParams();
            fill.weight = avance;
            holder.progressFill.setLayoutParams(fill);
            LinearLayout.LayoutParams rest = (LinearLayout.LayoutParams) holder.progressRest.getLayoutParams();
            rest.weight = Math.max(100 - avance, 0);
            holder.progressRest.setLayoutParams(rest);
        } else {
            holder.blockProgreso.setVisibility(View.GONE);
        }

        holder.tvPieIzq.setText(c.getString(R.string.ordenes_avance_pct, avance));
        holder.btnAccion.setText(R.string.tecnico_card_accion_detalles);
        // Outlined: sin relleno fijo (transparente en dark), borde y texto de accion.
        holder.btnAccion.setBackgroundTintList(ContextCompat.getColorStateList(
                c, android.R.color.transparent));
        holder.btnAccion.setTextColor(ContextCompat.getColor(c, R.color.action_primary));
        holder.btnAccion.setIconResource(R.drawable.ic_build);
        holder.btnAccion.setIconTint(ContextCompat.getColorStateList(c, R.color.action_primary));
        holder.btnAccion.setStrokeColor(ContextCompat.getColorStateList(c, R.color.action_primary));
        holder.btnAccion.setStrokeWidth(1);

        int bandColor = "TERMINADA".equals(estado) || "PAGADA".equals(estado)
                || "FINALIZADA".equals(estado) ? R.color.status_success_emerald
                : ("CANCELADA".equals(estado) ? R.color.status_danger
                : (enProceso ? R.color.action_primary : R.color.status_info_accent_strong));
        holder.banda.setBackgroundTintList(ContextCompat.getColorStateList(c, bandColor));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onVerDetalle(o);
        });
    }

    @Override
    public int getItemCount() {
        return ordenes.size();
    }

    static class OrdenViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNumero;
        final LinearLayout prioChip;
        final ImageView prioIcon;
        final TextView prioTxt;
        final LinearLayout estadoPill;
        final ImageView estadoIcon;
        final TextView estadoTxt;
        final TextView tvVehiculo;
        final TextView tvPlaca;
        final TextView tvServicio;
        final LinearLayout stripDatos;
        final TextView tvUbicacion;
        final TextView tvIngreso;
        final TextView tvTiempoEst;
        final LinearLayout blockProgreso;
        final TextView tvProgresoPct;
        final View progressFill;
        final View progressRest;
        final TextView tvPieIzq;
        final MaterialButton btnAccion;
        final View banda;

        OrdenViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tv_numero);
            prioChip = itemView.findViewById(R.id.prio_chip);
            prioIcon = itemView.findViewById(R.id.prio_icon);
            prioTxt = itemView.findViewById(R.id.prio_txt);
            estadoPill = itemView.findViewById(R.id.estado_pill);
            estadoIcon = itemView.findViewById(R.id.estado_icon);
            estadoTxt = itemView.findViewById(R.id.estado_txt);
            tvVehiculo = itemView.findViewById(R.id.tv_vehiculo);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvServicio = itemView.findViewById(R.id.tv_servicio);
            stripDatos = itemView.findViewById(R.id.strip_datos);
            tvUbicacion = itemView.findViewById(R.id.tv_ubicacion);
            tvIngreso = itemView.findViewById(R.id.tv_ingreso);
            tvTiempoEst = itemView.findViewById(R.id.tv_tiempo_est);
            blockProgreso = itemView.findViewById(R.id.block_progreso);
            tvProgresoPct = itemView.findViewById(R.id.tv_progreso_pct);
            progressFill = itemView.findViewById(R.id.progress_fill);
            progressRest = itemView.findViewById(R.id.progress_rest);
            tvPieIzq = itemView.findViewById(R.id.tv_pie_izq);
            btnAccion = itemView.findViewById(R.id.btn_accion);
            banda = itemView.findViewById(R.id.banda);
        }
    }
}
