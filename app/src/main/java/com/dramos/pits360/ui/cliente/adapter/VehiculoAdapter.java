package com.dramos.pits360.ui.cliente.adapter;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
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
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.FotoLocalStore;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.util.AdjuntoUrlRepo;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.data.util.Combustible;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.widget.ImagenRemota;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VehiculoAdapter extends RecyclerView.Adapter<VehiculoAdapter.VehiculoViewHolder> {

    // Sin recurso para "Sincronizado": se fija aqui hasta que se agregue a strings.xml.
    private static final String TEXTO_SINCRONIZADO = "Sincronizado";

    public interface OnVehiculoActionsListener {
        void onVerFicha(Vehiculo vehiculo);
    }

    public interface OnAgendarListener {
        void onAgendar(Vehiculo vehiculo);
    }

    private static class VehiculoItem {
        final Vehiculo vehiculo;
        final boolean conAlerta;

        VehiculoItem(Vehiculo vehiculo, boolean conAlerta) {
            this.vehiculo = vehiculo;
            this.conAlerta = conAlerta;
        }
    }

    private final List<VehiculoItem> items = new ArrayList<>();
    private OnVehiculoActionsListener listener;
    private OnAgendarListener agendarListener;

    public static final Map<String, Bitmap> fotoCache = new HashMap<>();
    private static final ExecutorService fotoExecutor = Executors.newFixedThreadPool(2);

    /** Ids de los vehiculos con cambios locales sin subir (Room -> API). */
    private volatile Set<String> idsPendientes = new HashSet<>();
    private final ExecutorService pendientesExecutor = Executors.newSingleThreadExecutor();
    private Context contexto;
    private boolean pendientesCargados;

    public void setOnVehiculoActionsListener(OnVehiculoActionsListener listener) {
        this.listener = listener;
    }

    public void setOnAgendarListener(OnAgendarListener listener) {
        this.agendarListener = listener;
    }

    public void setVehiculos(List<Vehiculo> vehiculos) {
        items.clear();
        for (int i = 0; i < vehiculos.size(); i++) {
            // Primer vehículo: variante con alerta preventiva; resto: en norma
            items.add(new VehiculoItem(vehiculos.get(i), i == 0));
        }
        pendientesCargados = false;
        refrescarPendientes();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VehiculoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_vehiculo, parent, false);
        if (contexto == null) {
            contexto = parent.getContext().getApplicationContext();
        }
        refrescarPendientes();
        return new VehiculoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VehiculoViewHolder holder, int position) {
        VehiculoItem item = items.get(position);
        Vehiculo v = item.vehiculo;
        holder.tvNombre.setText(v.marca + " " + v.modelo);
        holder.tvAnio.setText(String.valueOf(v.anio));
        holder.tvPlaca.setText(v.placa);
        holder.tvKilometraje.setText(String.format("%,d km", v.kilometraje));
        // Sin odometro no hay pill: evita el chip vacio sobre la foto.
        holder.loKm.setVisibility(v.kilometraje > 0 ? View.VISIBLE : View.GONE);
        String combustible = Combustible.etiqueta(v.combustible);
        holder.tvCombustible.setText(combustible);
        holder.tvCombustible.setVisibility(combustible == null ? View.GONE : View.VISIBLE);
        if (v.descripcion != null) holder.tvDescripcion.setText(v.descripcion);

        // Pill de estado de sincronizacion: el vehiculo aun no subio al API.
        Context ctx = holder.itemView.getContext();
        if (v.id != null && idsPendientes.contains(v.id)) {
            holder.tvEstadoSync.setText(R.string.ordenes_estado_pendiente);
            holder.tvEstadoSync.setBackgroundTintList(ContextCompat.getColorStateList(ctx,
                    R.color.status_warning_bg));
            holder.tvEstadoSync.setTextColor(ContextCompat.getColor(ctx, R.color.text_warning));
        } else {
            holder.tvEstadoSync.setText(TEXTO_SINCRONIZADO);
            holder.tvEstadoSync.setBackgroundTintList(ContextCompat.getColorStateList(ctx,
                    R.color.status_success_bg));
            holder.tvEstadoSync.setTextColor(ContextCompat.getColor(ctx, R.color.text_success));
        }

        if (item.conAlerta) {
            holder.loServicio.setVisibility(View.VISIBLE);
            holder.loInfo.setVisibility(View.GONE);
            holder.tvProgresoE.setText(R.string.item_progreso_alerta);
            holder.tvProgresoVal.setText(R.string.item_progreso_alerta_val);
            holder.tvProgresoVal.setTextColor(holder.itemView.getContext()
                    .getColor(R.color.status_warning));
            holder.vProgreso.getBackground().setTint(holder.itemView.getContext()
                    .getColor(R.color.status_warning));
            holder.vProgreso.getLayoutParams().width = dp(holder.itemView, 293);
            holder.btnPrimario.setText(R.string.home_agendar);
            holder.btnPrimario.setIconResource(R.drawable.ic_calendar_month);
            // Blueprint C2: la tarjeta con alerta abre con Agendar en primario.
            setPrimario(holder.btnPrimario, true);
            holder.btnSecundario.setText(R.string.garaje_ver_ficha);
            holder.btnSecundario.setIconResource(R.drawable.ic_assignment);
        } else {
            holder.loServicio.setVisibility(View.GONE);
            holder.loInfo.setVisibility(View.VISIBLE);
            holder.tvProgresoE.setText(R.string.item_progreso_ok);
            holder.tvProgresoVal.setText(R.string.item_progreso_ok_val);
            holder.tvProgresoVal.setTextColor(holder.itemView.getContext()
                    .getColor(R.color.status_success));
            holder.vProgreso.getBackground().setTint(holder.itemView.getContext()
                    .getColor(R.color.status_success_emerald));
            holder.vProgreso.getLayoutParams().width = dp(holder.itemView, 156);
            holder.btnPrimario.setText(R.string.garaje_historial);
            holder.btnPrimario.setIconResource(R.drawable.ic_history);
            // Blueprint C2: la segunda tarjeta usa SOLO Button/SecondaryIcon.
            setPrimario(holder.btnPrimario, false);
            holder.btnSecundario.setText(R.string.garaje_gestionar);
            holder.btnSecundario.setIconResource(R.drawable.ic_settings);
        }
        holder.vProgreso.requestLayout();

        // Foto real del vehiculo (adjunto CLIENTE_VEHICULO), con cache y guard contra reciclaje.
        holder.itemView.setTag(v.id);
        ImagenRemota.cargar(holder.ivFoto, null, R.drawable.img_fallback);
        cargarFoto(holder, v.id);

        // Blueprint C2: la fila completa de la tarjeta abre la ficha (C3).
        holder.itemView.setOnClickListener(view -> {
            if (listener != null) listener.onVerFicha(v);
        });
        holder.btnSecundario.setOnClickListener(view -> {
            if (listener != null) listener.onVerFicha(v);
        });
        // La tarjeta con alerta usa Agendar como primario; el resto abre su ficha.
        holder.btnPrimario.setOnClickListener(view -> {
            if (item.conAlerta) {
                if (agendarListener != null) agendarListener.onAgendar(v);
            } else if (listener != null) {
                listener.onVerFicha(v);
            }
        });
    }

    /** Lee de Room los ids con cambios sin subir: los usa el pill de estado de cada fila. */
    private void refrescarPendientes() {
        Context c = contexto;
        if (c == null || pendientesCargados) return;
        pendientesCargados = true;
        pendientesExecutor.execute(() -> {
            Set<String> ids = new HashSet<>();
            try {
                for (VehiculoEntity e : AppDatabase.getInstance(c).vehiculoDao().getPendientes()) {
                    ids.add(e.id);
                }
            } catch (Exception ignored) {
                // Sin base local: todas las filas se ven como sincronizadas.
            }
            idsPendientes = ids;
            new Handler(Looper.getMainLooper()).post(() -> {
                try {
                    notifyDataSetChanged();
                } catch (IllegalStateException ignored) {
                    // RecyclerView calculando layout: se repinta en el siguiente bind.
                }
            });
        });
    }

    private void cargarFoto(VehiculoViewHolder holder, String vehiculoId) {
        if (vehiculoId == null) return;
        Bitmap cached = fotoCache.get(vehiculoId);
        if (cached != null) {
            holder.ivFoto.setImageBitmap(cached);
            return;
        }
        Context ctx = holder.itemView.getContext().getApplicationContext();
        // La foto local manda: si hay ruta en Room se muestra esa (funciona sin red).
        fotoExecutor.execute(() -> {
            VehiculoEntity entity = entidadLocal(ctx, vehiculoId);
            String ruta = entity != null ? entity.fotoLocalPath : null;
            if (ruta != null) {
                Bitmap local = FotoLocalStore.leer(ruta);
                if (local != null) {
                    fotoCache.put(vehiculoId, local);
                    holder.ivFoto.post(() -> {
                        Object tag = holder.itemView.getTag();
                        if (vehiculoId.equals(tag)) {
                            holder.ivFoto.setImageBitmap(local);
                        }
                    });
                    return;
                }
            }
            // Sin foto local: la url guardada o el adjunto remoto del API, via Coil.
            String url = entity != null ? entity.fotoUrl : null;
            if (url != null && !url.isEmpty()) {
                mostrarRemota(holder, vehiculoId, url);
                return;
            }
            AdjuntoUrlRepo.urlDeVehiculo(ctx, vehiculoId, new Callback<String>() {
                @Override
                public void onSuccess(String remota) {
                    if (remota != null && !remota.isEmpty()) {
                        mostrarRemota(holder, vehiculoId, remota);
                    }
                }

                @Override
                public void onError(String message) {
                    // keep default placeholder
                }
            });
        });
    }

    private void mostrarRemota(VehiculoViewHolder holder, String vehiculoId, String url) {
        holder.ivFoto.post(() -> {
            if (vehiculoId.equals(holder.itemView.getTag())) {
                ImagenRemota.cargar(holder.ivFoto, CloudinaryUrls.paraLista(url),
                        R.drawable.img_fallback);
            }
        });
    }

    /** Fila local del vehiculo (null si no esta en Room). */
    private static VehiculoEntity entidadLocal(Context ctx, String vehiculoId) {
        try {
            return AppDatabase.getInstance(ctx).vehiculoDao().getById(vehiculoId);
        } catch (Exception ignored) {
            // Sin base local: se sigue con el adjunto remoto.
            return null;
        }
    }

    /** MaterialButton no cambia de estilo en runtime: se repinta a mano. */
    private static void setPrimario(com.google.android.material.button.MaterialButton button,
                                    boolean primario) {
        android.content.res.ColorStateList fondo = android.content.res.ColorStateList.valueOf(
                button.getContext().getColor(
                        primario ? R.color.action_primary : R.color.bg_app));
        int tinta = button.getContext().getColor(
                primario ? R.color.text_on_action : R.color.text_primary);
        button.setBackgroundTintList(fondo);
        button.setTextColor(tinta);
        button.setIconTint(android.content.res.ColorStateList.valueOf(tinta));
        button.setStrokeColor(android.content.res.ColorStateList.valueOf(
                button.getContext().getColor(R.color.border_input)));
        button.setStrokeWidth(primario ? 0 : dp(button, 1));
    }

    private static int dp(View view, int value) {
        return (int) (value * view.getResources().getDisplayMetrics().density);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VehiculoViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivFoto;
        final TextView tvNombre;
        final TextView tvAnio;
        final TextView tvDescripcion;
        final TextView tvPlaca;
        final TextView tvKilometraje;
        final LinearLayout loKm;
        final TextView tvCombustible;
        final LinearLayout loServicio;
        final LinearLayout loInfo;
        final TextView tvProgresoE;
        final TextView tvProgresoVal;
        final View vProgreso;
        final com.google.android.material.button.MaterialButton btnPrimario;
        final com.google.android.material.button.MaterialButton btnSecundario;
        final TextView tvEstadoSync;

        VehiculoViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFoto = itemView.findViewById(R.id.iv_foto);
            tvNombre = itemView.findViewById(R.id.tv_nombre);
            tvAnio = itemView.findViewById(R.id.tv_anio);
            tvDescripcion = itemView.findViewById(R.id.tv_descripcion);
            tvPlaca = itemView.findViewById(R.id.tv_placa);
            tvKilometraje = itemView.findViewById(R.id.tv_kilometraje);
            loKm = itemView.findViewById(R.id.lo_km);
            tvCombustible = itemView.findViewById(R.id.tv_combustible);
            loServicio = itemView.findViewById(R.id.lo_servicio);
            loInfo = itemView.findViewById(R.id.lo_info);
            tvProgresoE = itemView.findViewById(R.id.tv_progreso_etq);
            tvProgresoVal = itemView.findViewById(R.id.tv_progreso_val);
            vProgreso = itemView.findViewById(R.id.v_progreso);
            btnPrimario = itemView.findViewById(R.id.btn_primario);
            btnSecundario = itemView.findViewById(R.id.btn_secundario);

            // Pill de sincronizacion: el layout no tiene hueco para el, se agrega en codigo.
            tvEstadoSync = new TextView(itemView.getContext());
            tvEstadoSync.setBackgroundResource(R.drawable.bg_pill);
            tvEstadoSync.setTextSize(10f);
            tvEstadoSync.setPadding(dp(itemView, 8), dp(itemView, 2), dp(itemView, 8), dp(itemView, 2));
            LinearLayout cabecera = (LinearLayout) tvPlaca.getParent();
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMarginStart(dp(itemView, 6));
            cabecera.addView(tvEstadoSync, params);
        }
    }
}
