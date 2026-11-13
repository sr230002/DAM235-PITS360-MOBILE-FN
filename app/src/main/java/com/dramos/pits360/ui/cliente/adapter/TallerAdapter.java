package com.dramos.pits360.ui.cliente.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.widget.ImagenRemota;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TallerAdapter extends RecyclerView.Adapter<TallerAdapter.TallerViewHolder> {

    public interface OnTallerActionsListener {
        void onTallerClick(Taller taller);
        void onAgendar(Taller taller);
        void onVerMapa(Taller taller);
    }

    private final List<Taller> talleres = new ArrayList<>();
    private OnTallerActionsListener listener;

    public void setOnTallerActionsListener(OnTallerActionsListener listener) {
        this.listener = listener;
    }

    public void setTalleres(List<Taller> talleres) {
        this.talleres.clear();
        this.talleres.addAll(talleres);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TallerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_taller, parent, false);
        return new TallerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TallerViewHolder holder, int position) {
        Taller t = talleres.get(position);
        holder.tvNombre.setText(t.nombre);
        holder.tvDescripcion.setText(t.descripcion != null ? t.descripcion : "");
        holder.tvRating.setText(t.rating > 0 ? String.format(Locale.US, "%.1f", t.rating) : "—");
        holder.tvDireccion.setText(t.direccion != null ? t.direccion : "");
        ImagenRemota.cargar(holder.ivFoto, CloudinaryUrls.paraLista(t.fotoUrl),
                R.drawable.img_fallback);

        // Sin datos reales de distancia, tiempo ni reviews.
        holder.tvGoogleReviews.setVisibility(View.GONE);
        holder.tvDistancia.setVisibility(View.GONE);
        holder.tvTiempo.setVisibility(View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onTallerClick(t);
        });
        holder.btnAgendar.setOnClickListener(v -> {
            if (listener != null) listener.onAgendar(t);
        });
        holder.btnBrujula.setOnClickListener(v -> {
            if (listener != null) listener.onVerMapa(t);
        });
    }

    @Override
    public int getItemCount() {
        return talleres.size();
    }

    static class TallerViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivFoto;
        final TextView tvNombre;
        final TextView tvDescripcion;
        final TextView tvDireccion;
        final TextView tvRating;
        final TextView tvGoogleReviews;
        final TextView tvDistancia;
        final TextView tvTiempo;
        final com.google.android.material.button.MaterialButton btnAgendar;
        final View btnBrujula;

        TallerViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFoto = itemView.findViewById(R.id.iv_taller_foto);
            tvNombre = itemView.findViewById(R.id.tv_nombre);
            tvDescripcion = itemView.findViewById(R.id.tv_descripcion);
            tvDireccion = itemView.findViewById(R.id.tv_direccion);
            tvRating = itemView.findViewById(R.id.tv_rating);
            tvGoogleReviews = itemView.findViewById(R.id.tv_google_reviews);
            tvDistancia = itemView.findViewById(R.id.tv_distancia);
            tvTiempo = itemView.findViewById(R.id.tv_tiempo);
            btnAgendar = itemView.findViewById(R.id.btn_agendar);
            btnBrujula = itemView.findViewById(R.id.btn_brujula);
        }
    }
}
