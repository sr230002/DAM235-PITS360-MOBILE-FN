package com.dramos.pits360.ui.admin.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.ui.widget.ImagenRemota;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** D6-Catalogo: tarjetas Card/ServiceCatalog con los servicios reales del API. */
public class ServicioCatalogoAdapter extends RecyclerView.Adapter<ServicioCatalogoAdapter.ServicioViewHolder> {

    public interface OnServicioClickListener {
        void onEditar(Servicio servicio);
        void onEliminar(Servicio servicio);
    }

    private final List<Servicio> servicios = new ArrayList<>();
    private OnServicioClickListener listener;

    public void setOnServicioClickListener(OnServicioClickListener listener) {
        this.listener = listener;
    }

    public void setServicios(List<Servicio> servicios) {
        this.servicios.clear();
        this.servicios.addAll(servicios);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ServicioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_servicio_catalogo, parent, false);
        return new ServicioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServicioViewHolder holder, int position) {
        Servicio s = servicios.get(position);
        holder.tvNombre.setText(s.nombre);
        holder.tvDescripcion.setText(s.descripcion);
        holder.tvPrecio.setText(String.format(Locale.US, "$%.2f", s.precio));
        holder.tvDuracion.setText(holder.itemView.getContext()
                .getString(R.string.adm6_duracion_min, s.duracion));

        // Sin foto se queda el icono de respaldo del layout.
        boolean conFoto = s.fotoUrl != null && !s.fotoUrl.trim().isEmpty();
        holder.ivFoto.setVisibility(conFoto ? View.VISIBLE : View.GONE);
        if (conFoto) {
            ImagenRemota.cargar(holder.ivFoto, CloudinaryUrls.paraLista(s.fotoUrl),
                    R.drawable.img_fallback);
        }

        holder.btnEditar.setOnClickListener(v -> {
            if (listener != null) listener.onEditar(s);
        });
        holder.btnEliminar.setOnClickListener(v -> {
            if (listener != null) listener.onEliminar(s);
        });
    }

    @Override
    public int getItemCount() {
        return servicios.size();
    }

    static class ServicioViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNombre;
        final TextView tvDescripcion;
        final TextView tvPrecio;
        final TextView tvDuracion;
        final ImageView ivFoto;
        final ImageView btnEditar;
        final ImageView btnEliminar;

        ServicioViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tv_nombre);
            tvDescripcion = itemView.findViewById(R.id.tv_descripcion);
            tvPrecio = itemView.findViewById(R.id.tv_precio);
            tvDuracion = itemView.findViewById(R.id.tv_duracion);
            ivFoto = itemView.findViewById(R.id.iv_servicio_foto);
            btnEditar = itemView.findViewById(R.id.btn_editar);
            btnEliminar = itemView.findViewById(R.id.btn_eliminar);
        }
    }
}
