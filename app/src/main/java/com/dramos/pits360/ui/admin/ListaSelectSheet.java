package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.dramos.pits360.R;
import com.dramos.pits360.databinding.BottomSheetListaBinding;
import com.dramos.pits360.databinding.ItemListaSelectBinding;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Selector generico para talleres, servicios y tecnicos. El llamador carga los datos y los
 * pasa ya resueltos en {@link #newInstance}; la hoja solo pinta estados y devuelve el id
 * elegido por fragment result ({@link #RESULT_KEY}). Un item con id null es la fila de
 * accion "crear".
 */
public class ListaSelectSheet extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "item_elegido";
    public static final String RESULT_ID = "id";
    public static final String RESULT_TITULO = "titulo";
    public static final String RESULT_SUBTITULO = "subtitulo";

    private static final String ARG_TITULO = "titulo";
    private static final String ARG_SUBTITULO = "subtitulo";
    private static final String ARG_SELECCIONADO = "seleccionadoId";
    private static final String ARG_ITEMS = "items";

    private BottomSheetListaBinding binding;

    /** Fila del selector. Serializable porque viaja en los argumentos del fragment. */
    public static final class Item implements Serializable {
        public final String id;
        public final String titulo;
        public final String subtitulo;
        public final int iconoRes;

        public Item(@Nullable String id, String titulo, @Nullable String subtitulo, int iconoRes) {
            this.id = id;
            this.titulo = titulo;
            this.subtitulo = subtitulo;
            this.iconoRes = iconoRes;
        }

        public Item(@Nullable String id, String titulo, @Nullable String subtitulo) {
            this(id, titulo, subtitulo, 0);
        }
    }

    public static ListaSelectSheet newInstance(String titulo, @Nullable String subtitulo,
                                               @Nullable String seleccionadoId,
                                               List<Item> items) {
        ListaSelectSheet sheet = new ListaSelectSheet();
        Bundle args = new Bundle();
        args.putString(ARG_TITULO, titulo);
        args.putString(ARG_SUBTITULO, subtitulo);
        args.putString(ARG_SELECCIONADO, seleccionadoId);
        args.putSerializable(ARG_ITEMS, new ArrayList<>(items));
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetListaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = getArguments() != null ? getArguments() : Bundle.EMPTY;
        binding.tvTitulo.setText(args.getString(ARG_TITULO));

        String subtitulo = args.getString(ARG_SUBTITULO);
        binding.tvSubtitulo.setText(subtitulo);
        binding.tvSubtitulo.setVisibility(subtitulo == null || subtitulo.isEmpty()
                ? View.GONE : View.VISIBLE);

        ItemsAdapter adapter = new ItemsAdapter(args.getString(ARG_SELECCIONADO));
        binding.rvItems.setAdapter(adapter);
        List<Item> items = items(args);
        adapter.setItems(items);

        binding.boxCargando.setVisibility(View.GONE);
        binding.boxVacio.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvItems.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        binding.tvVacio.setText(R.string.cat_sin_resultados);

        binding.btnCerrar.setOnClickListener(v -> dismiss());
    }

    @SuppressWarnings("unchecked")
    private static List<Item> items(Bundle args) {
        Serializable guardado = args.getSerializable(ARG_ITEMS);
        return guardado instanceof List ? (List<Item>) guardado : new ArrayList<>();
    }

    @Override
    public void onStart() {
        super.onStart();
        View sheet = getDialog() == null ? null
                : getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (sheet != null) {
            BottomSheetBehavior<View> comportamiento = BottomSheetBehavior.from(sheet);
            comportamiento.setState(BottomSheetBehavior.STATE_EXPANDED);
            comportamiento.setSkipCollapsed(true);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void elegir(Item item) {
        Bundle resultado = new Bundle();
        resultado.putString(RESULT_ID, item.id);
        resultado.putString(RESULT_TITULO, item.titulo);
        resultado.putString(RESULT_SUBTITULO, item.subtitulo);
        getParentFragmentManager().setFragmentResult(RESULT_KEY, resultado);
        dismiss();
    }

    /** Fila de item_lista_select.xml; la seleccion se pinta con setActivated. */
    private class ItemsAdapter extends RecyclerView.Adapter<ItemsAdapter.VH> {

        private final List<Item> items = new ArrayList<>();
        private final String seleccionadoId;

        ItemsAdapter(@Nullable String seleccionadoId) {
            this.seleccionadoId = seleccionadoId;
        }

        void setItems(List<Item> datos) {
            items.clear();
            items.addAll(datos);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemListaSelectBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Item item = items.get(position);
            holder.binding.tvTitulo.setText(item.titulo);
            holder.binding.tvSubtitulo.setText(item.subtitulo);
            holder.binding.tvSubtitulo.setVisibility(item.subtitulo == null
                    || item.subtitulo.isEmpty() ? View.GONE : View.VISIBLE);
            holder.binding.ivIcono.setVisibility(item.iconoRes == 0 ? View.GONE : View.VISIBLE);
            if (item.iconoRes != 0) {
                holder.binding.ivIcono.setImageResource(item.iconoRes);
            }
            boolean activado = item.id != null && item.id.equals(seleccionadoId);
            holder.itemView.setActivated(activado);
            holder.itemView.setOnClickListener(v -> elegir(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemListaSelectBinding binding;

            VH(ItemListaSelectBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
