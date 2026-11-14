package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dramos.pits360.MainActivity;
import com.dramos.pits360.R;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.databinding.FragmentTecnicosAdminBinding;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.User;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Tecnicos del taller desde el drawer admin. El admin scoped ve solo su taller
 * ({@link TalleresVisibles}); el super_admin ve todos. El alta reutiliza
 * TecnicoFormFragment, que ya trae el selector de taller para el admin global.
 */
public class TecnicosAdminFragment extends Fragment {

    private FragmentTecnicosAdminBinding binding;
    private TecnicoAdminAdapter adapter;
    private TallerRepository tallerRepository;
    private final List<User> todos = new ArrayList<>();
    private final Map<String, String> nombresTaller = new HashMap<>();
    /** Ya hubo una respuesta: en onResume se refresca sin volver a mostrar skeleton. */
    private boolean cargado;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTecnicosAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        adapter = new TecnicoAdminAdapter();
        binding.recyclerTecnicos.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerTecnicos.setAdapter(adapter);

        binding.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                pintar();
            }
        });

        binding.fabNuevoTecnico.setOnClickListener(v -> abrirFormulario());
    }

    @Override
    public void onResume() {
        super.onResume();
        // Vuelve del formulario: la lista se refresca.
        if (binding != null) cargar();
    }

    private void cargar() {
        if (!cargado) Cargando.lista(binding.boxLoading);
        Pits360Api api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();
        api.getUsuarios("tecnico").enqueue(new retrofit2.Callback<ApiResponse<List<User>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<User>>> call,
                                   Response<ApiResponse<List<User>>> response) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoading);
                cargado = true;
                ApiResponse<List<User>> envelope = response.body();
                if (response.isSuccessful() && envelope != null && envelope.data != null) {
                    todos.clear();
                    todos.addAll(envelope.data);
                    pintar();
                } else {
                    Snackbar.make(binding.getRoot(), "Error listando tecnicos: " + response.code(),
                            Snackbar.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<List<User>>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoading);
                cargado = true;
                Snackbar.make(binding.getRoot(), "Error de red: " + t.getMessage(),
                        Snackbar.LENGTH_LONG).show();
            }
        });
        if (nombresTaller.isEmpty()) cargarTalleres();
    }

    /** Nombres de taller para la linea de detalle; la lista ya pinta con ids. */
    private void cargarTalleres() {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) return;
                nombresTaller.clear();
                for (Taller taller : result) {
                    nombresTaller.put(taller.id, taller.nombre);
                }
                pintar();
            }

            @Override
            public void onError(String message) {
                // Sin nombres de taller la fila muestra solo el telefono.
            }
        });
    }

    private void pintar() {
        if (!isAdded() || binding == null || adapter == null) return;
        // Mientras carga no se pinta el estado vacio.
        if (binding.boxLoading.getVisibility() == View.VISIBLE) return;
        String texto = binding.etBuscar.getText().toString().trim().toLowerCase(Locale.ROOT);
        String propio = TalleresVisibles.propio(requireContext());
        List<User> visibles = new ArrayList<>();
        for (User usuario : todos) {
            if (propio != null && !propio.equals(usuario.tallerId)) continue;
            if (!texto.isEmpty() && !coincide(usuario.nombre, texto)
                    && !coincide(usuario.email, texto)) continue;
            visibles.add(usuario);
        }
        adapter.setTecnicos(visibles);
        boolean vacio = visibles.isEmpty();
        binding.tvEmpty.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerTecnicos.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    private void abrirFormulario() {
        abrirFormulario(null, null);
    }

    /** Alta sin tecnicoId; edicion con el mismo bundle que usa Configuracion. */
    private void abrirFormulario(@Nullable User tecnico) {
        String taller = tecnico != null ? tecnico.tallerId : null;
        abrirFormulario(tecnico != null ? tecnico.id : null, taller);
    }

    private void abrirFormulario(@Nullable String tecnicoId, @Nullable String tallerId) {
        Bundle args = new Bundle();
        String propio = tallerId != null ? tallerId : TalleresVisibles.propio(requireContext());
        if (propio != null) {
            // Admin scoped: su taller va fijo y el formulario lo deshabilita.
            args.putString("tallerId", propio);
        }
        if (tecnicoId != null) {
            args.putString("tecnicoId", tecnicoId);
        }
        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.action_tecnicosAdminFragment_to_tecnicoFormFragment, args);
    }

    private static boolean coincide(String valor, String texto) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(texto);
    }

    private static String iniciales(String valor) {
        if (valor == null || valor.trim().isEmpty()) return "—";
        StringBuilder sb = new StringBuilder();
        for (String parte : valor.trim().split("\\s+")) {
            if (!parte.isEmpty()) {
                sb.append(Character.toUpperCase(parte.charAt(0)));
                if (sb.length() == 2) break;
            }
        }
        return sb.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class TecnicoAdminAdapter extends RecyclerView.Adapter<TecnicoAdminAdapter.VH> {

        private final List<User> items = new ArrayList<>();

        void setTecnicos(List<User> tecnicos) {
            items.clear();
            items.addAll(tecnicos);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_tecnico_admin, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            User usuario = items.get(position);
            holder.tvNombre.setText(usuario.nombre);
            holder.tvEmail.setText(usuario.email);
            String iniciales = iniciales(usuario.nombre);
            ImagenRemota.cargarAvatar(holder.ivAvatar, usuario.fotoUrl, holder.tvAvatar, iniciales);

            List<String> partes = new ArrayList<>();
            if (usuario.telefono != null && !usuario.telefono.trim().isEmpty()) {
                partes.add(usuario.telefono);
            }
            String taller = usuario.tallerId != null ? nombresTaller.get(usuario.tallerId) : null;
            if (taller != null && !taller.trim().isEmpty()) {
                partes.add(taller);
            }
            holder.tvDetalle.setText(TextUtils.join(" · ", partes));
            holder.itemView.setOnClickListener(v -> abrirFormulario(usuario));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ImageView ivAvatar;
            final TextView tvAvatar;
            final TextView tvNombre;
            final TextView tvEmail;
            final TextView tvDetalle;

            VH(@NonNull View itemView) {
                super(itemView);
                ivAvatar = itemView.findViewById(R.id.iv_avatar);
                tvAvatar = itemView.findViewById(R.id.tv_avatar);
                tvNombre = itemView.findViewById(R.id.tv_nombre);
                tvEmail = itemView.findViewById(R.id.tv_email);
                tvDetalle = itemView.findViewById(R.id.tv_detalle);
            }
        }
    }
}
