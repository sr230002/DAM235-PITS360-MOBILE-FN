package com.dramos.pits360.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.AuthValidator;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.api.Pits360Api;
import com.dramos.pits360.data.api.RetrofitClient;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.data.api.dto.ApiResponse;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.databinding.FragmentStaffFormBinding;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.model.User;
import com.dramos.pits360.ui.Pits360Ui;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Response;

/**
 * Alta/edicion de staff (admin o tecnico) del super_admin: datos, rol y taller.
 * staffId en args = editar; ausente = crear. Solo super_admin.
 */
public class StaffFormFragment extends Fragment {

    private static final String ARG_STAFF_ID = "staffId";
    private static final String ARG_ROL = "rol";
    private static final String ROL_ADMIN = "admin";
    private static final String ROL_TECNICO = "tecnico";

    private FragmentStaffFormBinding binding;
    private Pits360Api api;
    private TallerRepository tallerRepository;
    private final List<Taller> talleres = new ArrayList<>();
    private String staffId;
    private String tallerId;
    /** Rol del arg: si falta, la busqueda prueba tecnico y luego admin. */
    @Nullable
    private String rolArg;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStaffFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.toggleRol.check(R.id.btn_rol_tecnico);
        if (!esSuperAdmin()) {
            binding.btnGuardar.setEnabled(false);
            snackbar(getString(R.string.admin_global_sin_permisos));
            Navigation.findNavController(view).navigateUp();
            return;
        }
        api = RetrofitClient.getInstance(requireContext().getApplicationContext()).getApi();
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());
        Bundle args = getArguments();
        staffId = args != null ? args.getString(ARG_STAFF_ID) : null;
        rolArg = args != null ? args.getString(ARG_ROL) : null;

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        binding.btnGuardar.setOnClickListener(v -> guardar());
        binding.tilTaller.setOnClickListener(v -> abrirSelectorTaller());
        binding.etTaller.setOnClickListener(v -> abrirSelectorTaller());

        getParentFragmentManager().setFragmentResultListener(ListaSelectSheet.RESULT_KEY,
                getViewLifecycleOwner(), (key, resultado) -> {
                    tallerId = resultado.getString(ListaSelectSheet.RESULT_ID);
                    binding.tilTaller.setError(null);
                    mostrarTaller();
                });

        if (staffId == null) {
            binding.topAppBar.setTitle(R.string.staff_nuevo);
        } else {
            binding.topAppBar.setTitle(R.string.staff_editar);
            binding.tilEmail.setEnabled(false);
            binding.etEmail.setEnabled(false);
            binding.tilPassword.setHint(R.string.cat_password_editar);
            cargarStaff(rolArg != null ? rolArg : ROL_TECNICO, rolArg == null);
        }
        cargarTalleres();
    }

    private boolean esSuperAdmin() {
        return "super_admin".equalsIgnoreCase(new TokenStore(requireContext()).getUserRol());
    }

    private void cargarTalleres() {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) return;
                talleres.clear();
                talleres.addAll(result);
                mostrarTaller();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                snackbar(message);
            }
        });
    }

    /** Busca el usuario en la lista del rol; sin rol en args reintenta con el otro. */
    private void cargarStaff(String rol, boolean reintentar) {
        binding.progress.setVisibility(View.VISIBLE);
        api.getUsuarios(rol).enqueue(new retrofit2.Callback<ApiResponse<List<User>>>() {
            @Override
            public void onResponse(Call<ApiResponse<List<User>>> call,
                                   Response<ApiResponse<List<User>>> response) {
                if (!isAdded() || binding == null) return;
                binding.progress.setVisibility(View.GONE);
                ApiResponse<List<User>> envelope = response.body();
                if (response.isSuccessful() && envelope != null && envelope.data != null) {
                    for (User usuario : envelope.data) {
                        if (staffId != null && staffId.equals(usuario.id)) {
                            pintar(usuario);
                            return;
                        }
                    }
                }
                if (reintentar) {
                    binding.progress.setVisibility(View.VISIBLE);
                    cargarStaff(ROL_ADMIN, false);
                    return;
                }
                snackbar(getString(R.string.staff_no_encontrado));
            }

            @Override
            public void onFailure(Call<ApiResponse<List<User>>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                binding.progress.setVisibility(View.GONE);
                snackbar("Error de red: " + t.getMessage());
            }
        });
    }

    private void pintar(User usuario) {
        texto(binding.etNombre, usuario.nombre);
        texto(binding.etEmail, usuario.email);
        texto(binding.etTelefono, usuario.telefono);
        binding.toggleRol.check(ROL_ADMIN.equalsIgnoreCase(usuario.rol)
                ? R.id.btn_rol_admin : R.id.btn_rol_tecnico);
        if (usuario.tallerId != null) {
            tallerId = usuario.tallerId;
            mostrarTaller();
        }
    }

    /** Pinta el nombre del taller elegido; si aun no llego la lista muestra el id. */
    private void mostrarTaller() {
        if (binding == null) return;
        String nombre = null;
        for (Taller taller : talleres) {
            if (taller.id.equals(tallerId)) {
                nombre = taller.nombre;
                break;
            }
        }
        binding.etTaller.setText(nombre != null ? nombre
                : tallerId != null ? tallerId : "");
    }

    private void abrirSelectorTaller() {
        if (talleres.isEmpty()) {
            snackbar(getString(R.string.cat_err_taller));
            return;
        }
        List<ListaSelectSheet.Item> items = new ArrayList<>();
        for (Taller taller : talleres) {
            items.add(new ListaSelectSheet.Item(taller.id, taller.nombre, taller.ciudad));
        }
        ListaSelectSheet.newInstance(getString(R.string.cat_seleccionar_taller), null,
                tallerId, items).show(getParentFragmentManager(), "taller_select");
    }

    private void guardar() {
        if (!validar()) return;
        TecnicoRequestDto dto = new TecnicoRequestDto();
        dto.nombre = texto(binding.etNombre);
        dto.telefono = texto(binding.etTelefono);
        dto.tallerId = tallerId;
        dto.rol = binding.toggleRol.getCheckedButtonId() == R.id.btn_rol_admin
                ? ROL_ADMIN : ROL_TECNICO;
        boolean crear = staffId == null;
        if (crear) {
            dto.email = texto(binding.etEmail);
            dto.password = texto(binding.etPassword);
        } else if (!texto(binding.etPassword).isEmpty()) {
            dto.password = texto(binding.etPassword);
        }

        ocupado(true);
        retrofit2.Callback<ApiResponse<TecnicoEntity>> callback =
                new retrofit2.Callback<ApiResponse<TecnicoEntity>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<TecnicoEntity>> call,
                                           Response<ApiResponse<TecnicoEntity>> response) {
                        if (!isAdded() || binding == null) return;
                        ApiResponse<TecnicoEntity> envelope = response.body();
                        if (response.isSuccessful() && envelope != null && envelope.data != null) {
                            salir(getString(R.string.cat_guardado));
                        } else {
                            ocupado(false);
                            snackbar(envelope != null && envelope.message != null
                                    ? envelope.message : "Error del servidor: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse<TecnicoEntity>> call, Throwable t) {
                        if (!isAdded() || binding == null) return;
                        ocupado(false);
                        snackbar("Error de red: " + t.getMessage());
                    }
                };
        if (crear) {
            api.crearTecnico(dto).enqueue(callback);
        } else {
            api.actualizarTecnico(staffId, dto).enqueue(callback);
        }
    }

    private boolean validar() {
        boolean ok = true;
        ok = requerido(binding.tilNombre, binding.etNombre, R.string.cat_err_nombre) && ok;
        ok = requerido(binding.tilTelefono, binding.etTelefono, R.string.cat_err_telefono) && ok;

        binding.tilTaller.setError(null);
        if (tallerId == null) {
            binding.tilTaller.setError(getString(R.string.cat_err_taller));
            ok = false;
        }

        binding.tilEmail.setError(null);
        if (staffId == null && AuthValidator.validarEmail(texto(binding.etEmail)) != null) {
            binding.tilEmail.setError(getString(R.string.cat_err_email));
            ok = false;
        }

        binding.tilPassword.setError(null);
        String password = texto(binding.etPassword);
        boolean crear = staffId == null;
        if ((crear || !password.isEmpty()) && !passwordValida(password)) {
            binding.tilPassword.setError(getString(R.string.cat_err_password));
            ok = false;
        }
        return ok;
    }

    private static boolean passwordValida(String password) {
        return password.length() >= 8
                && password.matches(".*[A-Za-z].*")
                && password.matches(".*\\d.*");
    }

    private boolean requerido(TextInputLayout til, EditText et, int error) {
        if (texto(et).isEmpty()) {
            til.setError(getString(error));
            return false;
        }
        til.setError(null);
        return true;
    }

    private void ocupado(boolean enCurso) {
        if (binding == null) return;
        binding.btnGuardar.setEnabled(!enCurso);
        binding.progress.setVisibility(enCurso ? View.VISIBLE : View.GONE);
    }

    private void salir(String mensaje) {
        if (!isAdded() || binding == null) return;
        ocupado(false);
        snackbar(mensaje);
        Navigation.findNavController(binding.getRoot()).navigateUp();
    }

    private void snackbar(String mensaje) {
        if (!isAdded()) return;
        Snackbar.make(requireActivity().findViewById(android.R.id.content), mensaje,
                Snackbar.LENGTH_SHORT).show();
    }

    private static String texto(EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void texto(EditText et, @Nullable String valor) {
        et.setText(valor != null ? valor : "");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
