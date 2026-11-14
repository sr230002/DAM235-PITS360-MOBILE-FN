package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.databinding.BottomSheetTalleresBinding;
import com.dramos.pits360.databinding.ItemTallerSelectBinding;
import com.dramos.pits360.model.Taller;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;

/**
 * Selector de taller para el alta de servicio. Devuelve el elegido por fragment
 * result ({@link #RESULT_KEY}) y el catalogo continua a ServicioForm.
 */
public class TalleresSheetFragment extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "taller_elegido";
    public static final String RESULT_ID = "tallerId";

    private BottomSheetTalleresBinding binding;
    private TallerRepository tallerRepository;
    private TalleresAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetTalleresBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());

        adapter = new TalleresAdapter(taller -> {
            Bundle resultado = new Bundle();
            resultado.putString(RESULT_ID, taller.id);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, resultado);
            dismiss();
        });
        binding.rvTalleres.setAdapter(adapter);
        binding.btnCerrarTalleres.setOnClickListener(v -> dismiss());
        cargar();
    }

    private void cargar() {
        binding.boxCargando.setVisibility(View.VISIBLE);
        binding.rvTalleres.setVisibility(View.GONE);
        binding.boxVacio.setVisibility(View.GONE);
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) return;
                binding.boxCargando.setVisibility(View.GONE);
                List<Taller> visibles = TalleresVisibles.de(requireContext(), result);
                adapter.setTalleres(visibles);
                binding.boxVacio.setVisibility(visibles.isEmpty() ? View.VISIBLE : View.GONE);
                binding.rvTalleres.setVisibility(visibles.isEmpty() ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.boxCargando.setVisibility(View.GONE);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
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

    /** Fila de item_taller_select.xml; la seleccion se pinta con setActivated. */
    private class TalleresAdapter extends RecyclerView.Adapter<TalleresAdapter.VH> {

        private final List<Taller> items = new ArrayList<>();
        private final Pick onPick;

        TalleresAdapter(Pick onPick) {
            this.onPick = onPick;
        }

        void setTalleres(List<Taller> talleres) {
            items.clear();
            items.addAll(talleres);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemTallerSelectBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Taller t = items.get(position);
            holder.binding.tvTallerNombre.setText(t.nombre != null ? t.nombre : t.id);
            holder.binding.tvTallerDetalle.setText(detalle(t));
            holder.binding.tvTallerIni.setText(iniciales(t.nombre));
            holder.itemView.setOnClickListener(v -> onPick.onPick(t));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemTallerSelectBinding binding;

            VH(ItemTallerSelectBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    interface Pick {
        void onPick(Taller taller);
    }

    private static String detalle(Taller t) {
        if (t.ciudad != null && !t.ciudad.trim().isEmpty()) return t.ciudad;
        return t.direccion != null ? t.direccion : "";
    }

    private static String iniciales(String valor) {
        if (valor == null || valor.trim().isEmpty()) return "—";
        String[] partes = valor.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length && i < 2; i++) {
            if (!partes[i].isEmpty()) {
                sb.append(Character.toUpperCase(partes[i].charAt(0)));
            }
        }
        return sb.length() > 0 ? sb.toString() : "—";
    }
}
