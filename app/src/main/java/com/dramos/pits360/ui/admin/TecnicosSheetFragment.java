package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.OrdenWorkflowRepository;
import com.dramos.pits360.data.OrdenWorkflowRepositoryImpl;
import com.dramos.pits360.databinding.BottomSheetTecnicosBinding;
import com.dramos.pits360.databinding.ItemTecnicoSelectBinding;
import com.dramos.pits360.model.Tecnico;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;

/**
 * Selector de tecnico de una OT. Devuelve el elegido por fragment result
 * ({@link #RESULT_KEY}) y el detalle lo asigna con el workflow.
 */
public class TecnicosSheetFragment extends BottomSheetDialogFragment {

    public static final String RESULT_KEY = "tecnico_elegido";
    public static final String RESULT_ID = "tecnicoId";
    public static final String RESULT_NOMBRE = "tecnicoNombre";
    public static final String ARG_TALLER = "tallerId";
    public static final String ARG_ACTUAL = "tecnicoId";

    private BottomSheetTecnicosBinding binding;
    private OrdenWorkflowRepository workflow;
    private TecnicosAdapter adapter;
    private String tallerId;
    private String seleccionadoId;

    public static TecnicosSheetFragment newInstance(String tallerId, String tecnicoId) {
        TecnicosSheetFragment fragment = new TecnicosSheetFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TALLER, tallerId);
        args.putString(ARG_ACTUAL, tecnicoId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetTecnicosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        workflow = new OrdenWorkflowRepositoryImpl(requireContext().getApplicationContext());
        if (getArguments() != null) {
            tallerId = getArguments().getString(ARG_TALLER);
            seleccionadoId = getArguments().getString(ARG_ACTUAL);
        }

        adapter = new TecnicosAdapter(tecnico -> {
            Bundle resultado = new Bundle();
            resultado.putString(RESULT_ID, tecnico.id);
            resultado.putString(RESULT_NOMBRE, tecnico.nombre != null ? tecnico.nombre : tecnico.id);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, resultado);
            dismiss();
        });
        binding.rvTecnicos.setAdapter(adapter);
        binding.btnCerrarTecnicos.setOnClickListener(v -> dismiss());
        cargar();
    }

    private void cargar() {
        binding.boxCargando.setVisibility(View.VISIBLE);
        binding.rvTecnicos.setVisibility(View.GONE);
        binding.boxVacio.setVisibility(View.GONE);
        // tallerId null = todos los tecnicos; el endpoint filtra cuando llega el id.
        workflow.tecnicos(tallerId, new Callback<List<Tecnico>>() {
            @Override
            public void onSuccess(List<Tecnico> result) {
                if (!isAdded() || binding == null) return;
                binding.boxCargando.setVisibility(View.GONE);
                List<Tecnico> filtrados = delTaller(result);
                adapter.setTecnicos(filtrados);
                binding.boxVacio.setVisibility(filtrados.isEmpty() ? View.VISIBLE : View.GONE);
                binding.rvTecnicos.setVisibility(filtrados.isEmpty() ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                binding.boxCargando.setVisibility(View.GONE);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private List<Tecnico> delTaller(List<Tecnico> result) {
        List<Tecnico> filtrados = new ArrayList<>();
        for (Tecnico tecnico : result) {
            if (tallerId == null || tallerId.equals(tecnico.tallerId)) {
                filtrados.add(tecnico);
            }
        }
        return filtrados;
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

    /** Fila de item_tecnico_select.xml; la seleccion se pinta con setActivated. */
    private class TecnicosAdapter extends RecyclerView.Adapter<TecnicosAdapter.VH> {

        private final List<Tecnico> items = new ArrayList<>();
        private final Pick onPick;

        TecnicosAdapter(Pick onPick) {
            this.onPick = onPick;
        }

        void setTecnicos(List<Tecnico> tecnicos) {
            items.clear();
            items.addAll(tecnicos);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemTecnicoSelectBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Tecnico t = items.get(position);
            holder.binding.tvTecnicoNombre.setText(t.nombre);
            // El modelo Tecnico no trae especialidad ni estado: email y telefono, si vienen.
            holder.binding.tvTecnicoDetalle.setText(detalle(t));
            holder.binding.tvTecnicoIni.setText(iniciales(t.nombre));
            holder.itemView.setActivated(t.id != null && t.id.equals(seleccionadoId));
            holder.itemView.setOnClickListener(v -> onPick.onPick(t));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemTecnicoSelectBinding binding;

            VH(ItemTecnicoSelectBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    interface Pick {
        void onPick(Tecnico tecnico);
    }

    private static String detalle(Tecnico t) {
        if (t.email != null && !t.email.trim().isEmpty()) return t.email;
        return t.telefono != null ? t.telefono : "";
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
