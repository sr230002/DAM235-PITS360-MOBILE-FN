package com.dramos.pits360.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.model.Orden;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fila de D3 (blueprint Card/OrderAdmin). Ahora pinta las ordenes reales del
 * repositorio (numero, estado, vehiculo, total, fecha, tecnico); los campos sin
 * backend (cliente) se muestran como "—".
 */
public class OrdenAdminAdapter extends RecyclerView.Adapter<OrdenAdminAdapter.OrdenViewHolder> {

    public interface OnOrdenClickListener {
        void onVerDetalle(String ordenId);
    }

    /** Estados reales de la API (mismo vocabulario que los chips de filtro). */
    public static final String EST_RECIBIDA = "RECIBIDA";
    public static final String EST_ASIGNADA = "ASIGNADA";
    public static final String EST_EN_PROCESO = "EN_PROCESO";
    public static final String EST_TERMINADA = "TERMINADA";
    public static final String EST_PAGADA = "PAGADA";
    public static final String EST_FINALIZADA = "FINALIZADA";
    public static final String EST_CANCELADA = "CANCELADA";

    private final List<Orden> ordenes = new ArrayList<>();
    private final List<Integer> visibles = new ArrayList<>();
    /** id de usuario (cliente o tecnico) a nombre visible. */
    private final Map<String, String> nombresUsuarios = new HashMap<>();

    private String filtroEstado;
    private String busqueda = "";
    private OnOrdenClickListener listener;

    public void setOnOrdenClickListener(OnOrdenClickListener listener) {
        this.listener = listener;
    }

    /** Nombres resueltos por la API: la orden solo trae el usuarioId. */
    public void setNombresUsuarios(Map<String, String> nombres) {
        nombresUsuarios.clear();
        if (nombres != null) nombresUsuarios.putAll(nombres);
        aplicarFiltro();
    }

    /** Aporta las ordenes reales; la ficha mostrada sale de cada Orden. */
    public void setOrdenes(List<Orden> ordenes) {
        this.ordenes.clear();
        if (ordenes != null) this.ordenes.addAll(ordenes);
        aplicarFiltro();
    }

    /** Estado a filtrar; null equivale a "Todas". */
    public void setFiltroEstado(String estado) {
        filtroEstado = estado;
        aplicarFiltro();
    }

    public void setBusqueda(String texto) {
        busqueda = texto != null ? texto.toLowerCase(Locale.getDefault()) : "";
        aplicarFiltro();
    }

    /** Conteo sobre la lista completa; null = todas. */
    public int contarPorEstado(String estado) {
        if (estado == null) return ordenes.size();
        int total = 0;
        for (Orden orden : ordenes) {
            if (estado.equals(normalizarEstado(orden.estado))) total++;
        }
        return total;
    }

    private void aplicarFiltro() {
        visibles.clear();
        for (int i = 0; i < ordenes.size(); i++) {
            Orden o = ordenes.get(i);
            String estado = normalizarEstado(o.estado);
            if (filtroEstado != null && !filtroEstado.equals(estado)) continue;
            if (!busqueda.isEmpty() && !coincide(o, busqueda)) continue;
            visibles.add(i);
        }
        notifyDataSetChanged();
    }

    private boolean coincide(Orden o, String busqueda) {
        String placa = (o.vehiculo != null && o.vehiculo.placa != null) ? o.vehiculo.placa : "";
        String vehiculo = (o.vehiculo != null)
                ? ((o.vehiculo.marca != null ? o.vehiculo.marca : "") + " " +
                   (o.vehiculo.modelo != null ? o.vehiculo.modelo : ""))
                : "";
        String cliente = o.usuarioId != null ? nombresUsuarios.get(o.usuarioId) : null;
        String texto = ((o.numero != null ? o.numero : "") + " " + placa + " " + vehiculo
                + " " + (cliente != null ? cliente : "")).toLowerCase(Locale.getDefault());
        return texto.contains(busqueda);
    }

    private static String normalizarEstado(String estado) {
        return estado != null ? estado.trim().toUpperCase(Locale.getDefault()) : "";
    }

    @NonNull
    @Override
    public OrdenViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_orden_admin, parent, false);
        return new OrdenViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrdenViewHolder holder, int position) {
        int indice = visibles.get(position);
        Orden o = ordenes.get(indice);
        String estado = normalizarEstado(o.estado);

        holder.tvNumero.setText(o.numero != null ? o.numero : (o.id != null ? o.id : "—"));

        String placa = (o.vehiculo != null && o.vehiculo.placa != null) ? o.vehiculo.placa : "—";
        holder.tvPlaca.setText(placa);

        String vehiculo = (o.vehiculo != null)
                ? (((o.vehiculo.marca != null ? o.vehiculo.marca : "") + " " +
                    (o.vehiculo.modelo != null ? o.vehiculo.modelo : "")).trim())
                : "—";
        if (vehiculo.isEmpty()) vehiculo = "—";
        holder.tvVehiculo.setText(vehiculo);

        String nombreCliente = o.usuarioId != null ? nombresUsuarios.get(o.usuarioId) : null;
        if (nombreCliente == null || nombreCliente.trim().isEmpty()) {
            nombreCliente = o.usuarioId != null ? o.usuarioId : "—";
        }
        holder.tvCliente.setText(holder.itemView.getContext().getString(R.string.adm_ordenes_cliente_etq)
                + " " + nombreCliente);

        holder.tvTotal.setText(o.total > 0 ? String.format(Locale.getDefault(), "$%.2f", o.total) : "—");

        String servicio = (o.trabajos != null && !o.trabajos.trim().isEmpty()) ? o.trabajos : "";
        holder.tvServicio.setText(servicio);
        holder.tvServicio.setVisibility(servicio.isEmpty() ? View.GONE : View.VISIBLE);

        String nombreTecnico = o.tecnicoId != null ? nombresUsuarios.get(o.tecnicoId) : null;
        if (nombreTecnico != null && !nombreTecnico.trim().isEmpty()) {
            holder.tvTecnicoIni.setText(iniciales(nombreTecnico));
            holder.tvTecnico.setText("Técnico: " + nombreTecnico);
        } else {
            String tecnicoId = o.tecnicoId;
            holder.tvTecnicoIni.setText((tecnicoId != null && tecnicoId.length() >= 2)
                    ? tecnicoId.substring(0, 2).toUpperCase(Locale.getDefault()) : "—");
            holder.tvTecnico.setText("Técnico: " + (tecnicoId != null ? tecnicoId : "—"));
        }

        holder.tvEstado.setText(estado);
        holder.tvEstado.setBackgroundTintList(ContextCompat.getColorStateList(
                holder.itemView.getContext(), getEstadoBg(estado)));

        holder.ivServicio.setImageResource(getServicioIcon(servicio));
        holder.ivServicio.setVisibility(servicio.isEmpty() ? View.GONE : View.VISIBLE);
        holder.ivServicio.setImageTintList(ContextCompat.getColorStateList(
                holder.itemView.getContext(), getEstadoAcento(estado)));

        holder.tvFecha.setText(o.fecha != null ? o.fecha : "—");

        final String ordenId = o.id;
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onVerDetalle(ordenId);
        });
    }

    @Override
    public int getItemCount() {
        return visibles.size();
    }

    /** Iniciales del nombre resuelto ("Beto Tecnico Demo" -> "BD"). */
    private static String iniciales(String nombre) {
        String[] partes = nombre.trim().split("\\s+");
        String ini = partes[0].substring(0, 1);
        if (partes.length > 1) {
            ini += partes[partes.length - 1].substring(0, 1);
        }
        return ini.toUpperCase(Locale.getDefault());
    }

    private static int getServicioIcon(String servicio) {
        if (servicio.contains("Diagnóstico Eléctrico")) return R.drawable.ic_battery_charging_full;
        if (servicio.contains("Frenos")) return R.drawable.ic_build;
        if (servicio.contains("Alineación")) return R.drawable.ic_speed;
        if (servicio.contains("Mantenimiento")) return R.drawable.ic_settings;
        return R.drawable.ic_oil_barrel;
    }

    private static int getEstadoBg(String estado) {
        if (EST_RECIBIDA.equals(estado)) return R.color.status_info_bg;
        if (EST_ASIGNADA.equals(estado) || EST_EN_PROCESO.equals(estado)) return R.color.action_subtle;
        if (EST_TERMINADA.equals(estado)) return R.color.status_success_bg;
        if (EST_PAGADA.equals(estado) || EST_FINALIZADA.equals(estado)) return R.color.status_success_bg_alt;
        if (EST_CANCELADA.equals(estado)) return R.color.status_danger_bg;
        return R.color.bg_subtle;
    }

    private static int getEstadoAcento(String estado) {
        if (EST_RECIBIDA.equals(estado)) return R.color.status_info;
        if (EST_ASIGNADA.equals(estado) || EST_EN_PROCESO.equals(estado)) return R.color.action_primary;
        if (EST_TERMINADA.equals(estado) || EST_PAGADA.equals(estado) || EST_FINALIZADA.equals(estado)) {
            return R.color.status_success_emerald;
        }
        if (EST_CANCELADA.equals(estado)) return R.color.status_danger;
        return R.color.text_muted;
    }

    static class OrdenViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNumero;
        final TextView tvPlaca;
        final TextView tvEstado;
        final TextView tvVehiculo;
        final TextView tvCliente;
        final TextView tvTotal;
        final TextView tvServicio;
        final ImageView ivServicio;
        final TextView tvTecnicoIni;
        final TextView tvTecnico;
        final TextView tvFecha;

        OrdenViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tv_numero);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvEstado = itemView.findViewById(R.id.tv_estado);
            tvVehiculo = itemView.findViewById(R.id.tv_vehiculo);
            tvCliente = itemView.findViewById(R.id.tv_cliente);
            tvTotal = itemView.findViewById(R.id.tv_total);
            tvServicio = itemView.findViewById(R.id.tv_servicio);
            ivServicio = itemView.findViewById(R.id.iv_servicio);
            tvTecnicoIni = itemView.findViewById(R.id.tv_tecnico_ini);
            tvTecnico = itemView.findViewById(R.id.tv_tecnico);
            tvFecha = itemView.findViewById(R.id.tv_fecha);
        }
    }
}