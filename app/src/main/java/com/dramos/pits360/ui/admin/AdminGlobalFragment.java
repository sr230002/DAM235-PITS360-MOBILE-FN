package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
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
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.databinding.FragmentAdminGlobalBinding;
import com.dramos.pits360.databinding.ItemAdminTallerBinding;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.User;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Administración global del super_admin: talleres y staff (admins y técnicos).
 * El admin scoped no entra: ve el estado "Sin permisos". Las altas reutilizan
 * TallerFormFragment y StaffFormFragment.
 */
public class AdminGlobalFragment extends Fragment {

    private static final int TAB_TALLERES = 0;
    private static final int TAB_USUARIOS = 1;
    private static final int FILTRO_TODOS = 0;
    private static final int FILTRO_ADMINS = 1;
    private static final int FILTRO_TECNICOS = 2;
    private static final String ROL_ADMIN = "admin";
    private static final String ROL_TECNICO = "tecnico";

    private FragmentAdminGlobalBinding binding;
    private TallerRepository tallerRepository;
    private Pits360Api api;
    private TallerAdapter tallerAdapter;
    private StaffAdapter staffAdapter;
    private final List<Taller> talleres = new ArrayList<>();
    private final List<User> usuarios = new ArrayList<>();
    private final Map<String, Integer> conteoPorTaller = new LinkedHashMap<>();
    private final Map<String, String> nombreTaller = new LinkedHashMap<>();
    private int tab = TAB_TALLERES;
    private int filtroRol = FILTRO_TODOS;
    private int pendientesUsuarios;
    private int cargaUsuarios;
    private boolean cargadoTalleres;
    private boolean cargadoUsuarios;
    @Nullable
    private String errorUsuarios;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminGlobalBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (!esSuperAdmin()) {
            binding.boxContenido.setVisibility(View.GONE);
            binding.fabAccion.setVisibility(View.GONE);
            binding.tvSinPermisos.setVisibility(View.VISIBLE);
            return;
        }
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());
        api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                ((MainActivity) requireActivity()).openDrawer());

        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.admin_global_talleres));
        binding.tabs.addTab(binding.tabs.newTab().setText(R.string.admin_global_usuarios));
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab seleccionada) {
                mostrarTab(seleccionada.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab seleccionada) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab seleccionada) {
            }
        });

        tallerAdapter = new TallerAdapter();
        binding.recyclerTalleres.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerTalleres.setAdapter(tallerAdapter);

        staffAdapter = new StaffAdapter();
        binding.recyclerUsuarios.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerUsuarios.setAdapter(staffAdapter);

        binding.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                pintarUsuarios();
            }
        });

        binding.fabAccion.setOnClickListener(v -> abrirFormulario());
        crearChipsRol();
        mostrarTab(TAB_TALLERES);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Vuelve de un formulario: se refrescan ambas listas.
        if (binding != null && esSuperAdmin()) cargar();
    }

    private boolean esSuperAdmin() {
        return "super_admin".equalsIgnoreCase(new TokenStore(requireContext()).getUserRol());
    }

    private void mostrarTab(int posicion) {
        tab = posicion;
        binding.boxTalleres.setVisibility(tab == TAB_TALLERES ? View.VISIBLE : View.GONE);
        binding.boxUsuarios.setVisibility(tab == TAB_USUARIOS ? View.VISIBLE : View.GONE);
        binding.fabAccion.setText(tab == TAB_TALLERES
                ? R.string.cat_nuevo_taller : R.string.admin_global_nuevo_usuario);
    }

    private void abrirFormulario() {
        if (tab == TAB_TALLERES) {
            Navigation.findNavController(binding.getRoot())
                    .navigate(R.id.action_adminGlobalFragment_to_tallerFormFragment);
            return;
        }
        if (talleres.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.cat_sin_talleres, Snackbar.LENGTH_SHORT).show();
            return;
        }
        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.action_adminGlobalFragment_to_staffFormFragment);
    }

    private void cargar() {
        cargarTalleres();
        cargarUsuarios();
    }

    private void cargarTalleres() {
        if (!cargadoTalleres) Cargando.lista(binding.boxLoadingTalleres);
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoadingTalleres);
                cargadoTalleres = true;
                talleres.clear();
                talleres.addAll(result);
                nombreTaller.clear();
                for (Taller taller : result) {
                    nombreTaller.put(taller.id, taller.nombre);
                }
                pintarTalleres();
                pintarUsuarios();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                Cargando.listo(binding.boxLoadingTalleres);
                cargadoTalleres = true;
                pintarTalleres();
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void cargarUsuarios() {
        if (!cargadoUsuarios) Cargando.lista(binding.boxLoadingUsuarios);
        usuarios.clear();
        errorUsuarios = null;
        pendientesUsuarios = 2;
        int token = ++cargaUsuarios;
        pedirUsuarios(ROL_ADMIN, token);
        pedirUsuarios(ROL_TECNICO, token);
    }

    private void pedirUsuarios(String rol, int token) {
        api.getUsuarios(rol).enqueue(new retrofit2.Callback<ApiResponse<List<User>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<User>>> call,
                                   Response<ApiResponse<List<User>>> response) {
                if (!isAdded() || binding == null || token != cargaUsuarios) return;
                ApiResponse<List<User>> envelope = response.body();
                if (response.isSuccessful() && envelope != null && envelope.data != null) {
                    usuarios.addAll(envelope.data);
                } else {
                    errorUsuarios = "Error listando usuarios: " + response.code();
                }
                terminarUsuarios();
            }

            @Override
            public void onFailure(Call<ApiResponse<List<User>>> call, Throwable t) {
                if (!isAdded() || binding == null || token != cargaUsuarios) return;
                errorUsuarios = "Error de red: " + t.getMessage();
                terminarUsuarios();
            }
        });
    }

    private void terminarUsuarios() {
        if (--pendientesUsuarios > 0) return;
        Cargando.listo(binding.boxLoadingUsuarios);
        cargadoUsuarios = true;
        // Un usuario puede venir en ambos roles: se queda la primera aparicion.
        Map<String, User> unicos = new LinkedHashMap<>();
        for (User usuario : usuarios) {
            if (usuario.id != null && !unicos.containsKey(usuario.id)) unicos.put(usuario.id, usuario);
        }
        usuarios.clear();
        usuarios.addAll(unicos.values());
        recalcularConteo();
        pintarUsuarios();
        pintarTalleres();
        if (errorUsuarios != null) {
            Snackbar.make(binding.getRoot(), errorUsuarios, Snackbar.LENGTH_LONG).show();
        }
    }

    private void recalcularConteo() {
        conteoPorTaller.clear();
        for (User usuario : usuarios) {
            if (usuario.tallerId == null) continue;
            conteoPorTaller.merge(usuario.tallerId, 1, Integer::sum);
        }
    }

    private void pintarTalleres() {
        if (!isAdded() || binding == null || tallerAdapter == null) return;
        if (binding.boxLoadingTalleres.getVisibility() == View.VISIBLE) return;
        tallerAdapter.setTalleres(talleres);
        boolean vacio = talleres.isEmpty();
        binding.tvEmptyTalleres.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerTalleres.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    private void pintarUsuarios() {
        if (!isAdded() || binding == null || staffAdapter == null) return;
        if (binding.boxLoadingUsuarios.getVisibility() == View.VISIBLE) return;
        String texto = binding.etBuscar.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<User> visibles = new ArrayList<>();
        for (User usuario : usuarios) {
            if (!pasaFiltroRol(usuario, filtroRol)) continue;
            if (!texto.isEmpty() && !coincide(usuario.nombre, texto)
                    && !coincide(usuario.email, texto)) continue;
            visibles.add(usuario);
        }
        staffAdapter.setUsuarios(visibles);
        boolean vacio = visibles.isEmpty();
        binding.tvEmptyUsuarios.setVisibility(vacio ? View.VISIBLE : View.GONE);
        binding.recyclerUsuarios.setVisibility(vacio ? View.GONE : View.VISIBLE);
    }

    /** 0 = todos, 1 = admins, 2 = tecnicos; un rol desconocido cuenta como tecnico. */
    static boolean pasaFiltroRol(User usuario, int filtroRol) {
        if (filtroRol == FILTRO_TODOS) return true;
        boolean admin = ROL_ADMIN.equalsIgnoreCase(usuario.rol);
        return filtroRol == FILTRO_ADMINS ? admin : !admin;
    }

    private void crearChipsRol() {
        if (binding == null) return;
        binding.chipsRol.removeAllViews();
        String[] etiquetas = {
                getString(R.string.admin_global_todos),
                getString(R.string.admin_global_admins),
                getString(R.string.cat_tecnicos)};
        for (int i = 0; i < etiquetas.length; i++) {
            TextView chip = new TextView(requireContext());
            chip.setText(etiquetas[i]);
            chip.setTextSize(12);
            chip.setTextColor(ContextCompat.getColorStateList(requireContext(),
                    R.color.text_chip_filtro));
            chip.setBackgroundResource(R.drawable.bg_chip_filtro);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(10), 0, dp(10), 0);
            chip.setSelected(i == filtroRol);
            chip.setFocusable(true);
            int indice = i;
            chip.setOnClickListener(v -> {
                filtroRol = indice;
                crearChipsRol();
                pintarUsuarios();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            lp.setMarginStart(dp(i == 0 ? 0 : 6));
            binding.chipsRol.addView(chip, lp);
        }
    }

    private int dp(int valor) {
        return Math.round(getResources().getDisplayMetrics().density * valor);
    }

    private static boolean coincide(String valor, String texto) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(texto);
    }

    private static String iniciales(@Nullable String valor) {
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

    private void abrirTaller(String tallerId) {
        Bundle args = new Bundle();
        args.putString("tallerId", tallerId);
        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.action_adminGlobalFragment_to_tallerFormFragment, args);
    }

    private void abrirStaff(User usuario) {
        Bundle args = new Bundle();
        args.putString("staffId", usuario.id);
        args.putString("rol", usuario.rol);
        Navigation.findNavController(binding.getRoot())
                .navigate(R.id.action_adminGlobalFragment_to_staffFormFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class TallerAdapter extends RecyclerView.Adapter<TallerAdapter.VH> {

        private final List<Taller> items = new ArrayList<>();

        void setTalleres(List<Taller> datos) {
            items.clear();
            items.addAll(datos);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(ItemAdminTallerBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            Taller taller = items.get(position);
            holder.binding.tvNombre.setText(taller.nombre);
            List<String> partes = new ArrayList<>();
            if (taller.ciudad != null && !taller.ciudad.trim().isEmpty()) {
                partes.add(taller.ciudad);
            }
            if (taller.telefono != null && !taller.telefono.trim().isEmpty()) {
                partes.add(taller.telefono);
            }
            holder.binding.tvDetalle.setText(TextUtils.join(" · ", partes));
            Integer conteo = conteoPorTaller.get(taller.id);
            holder.binding.tvUsuarios.setText(getString(R.string.admin_global_usuarios_fmt,
                    conteo != null ? conteo : 0));
            holder.itemView.setOnClickListener(v -> abrirTaller(taller.id));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final ItemAdminTallerBinding binding;

            VH(ItemAdminTallerBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    private class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.VH> {

        private final List<User> items = new ArrayList<>();

        void setUsuarios(List<User> datos) {
            items.clear();
            items.addAll(datos);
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
            ImagenRemota.cargarAvatar(holder.ivAvatar, usuario.fotoUrl, holder.tvAvatar,
                    iniciales(usuario.nombre));

            String rol = ROL_ADMIN.equalsIgnoreCase(usuario.rol)
                    ? getString(R.string.admin_global_rol_admin)
                    : getString(R.string.admin_global_rol_tecnico);
            String taller = usuario.tallerId != null ? nombreTaller.get(usuario.tallerId) : null;
            holder.tvDetalle.setText(taller != null && !taller.trim().isEmpty()
                    ? rol + " · " + taller : rol);
            holder.itemView.setOnClickListener(v -> abrirStaff(usuario));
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
