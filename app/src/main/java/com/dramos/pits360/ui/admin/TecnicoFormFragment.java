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
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.AuthValidator;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.api.dto.TecnicoRequestDto;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.databinding.FragmentTecnicoFormBinding;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.Pits360Ui;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/** Alta/edicion de tecnico de un taller. tallerId obligatorio; tecnicoId ausente = crear. */
public class TecnicoFormFragment extends Fragment {

    private static final String ARG_TALLER_ID = "tallerId";
    private static final String ARG_TECNICO_ID = "tecnicoId";

    private FragmentTecnicoFormBinding binding;
    private AdminCatalogoRepository adminRepository;
    private TallerRepository tallerRepository;
    private final List<Taller> talleres = new ArrayList<>();
    private String tallerId;
    private String tecnicoId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTecnicoFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext());
        tallerRepository = new TallerRepositoryImpl(requireContext().getApplicationContext());
        Bundle args = getArguments();
        tallerId = args != null ? args.getString(ARG_TALLER_ID) : null;
        tecnicoId = args != null ? args.getString(ARG_TECNICO_ID) : null;
        // Scoped: el taller lo fija la sesion; global: se elige en el selector.
        if (TalleresVisibles.scoped(requireContext())) {
            if (tallerId == null) {
                tallerId = TalleresVisibles.propio(requireContext());
            }
            binding.tilTaller.setEnabled(false);
        } else {
            binding.tilTaller.setOnClickListener(v -> abrirSelectorTaller());
            binding.etTaller.setOnClickListener(v -> abrirSelectorTaller());
        }

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        binding.btnGuardar.setOnClickListener(v -> guardar());

        getParentFragmentManager().setFragmentResultListener(ListaSelectSheet.RESULT_KEY,
                getViewLifecycleOwner(), (key, resultado) -> {
                    tallerId = resultado.getString(ListaSelectSheet.RESULT_ID);
                    binding.tilTaller.setError(null);
                    mostrarTaller();
                });

        if (tecnicoId == null) {
            binding.topAppBar.setTitle(R.string.cat_nuevo_tecnico);
        } else {
            binding.topAppBar.setTitle(R.string.cat_editar_tecnico);
            binding.tilEmail.setEnabled(false);
            binding.etEmail.setEnabled(false);
            binding.tilPassword.setHint(R.string.cat_password_editar);
            cargarTecnico();
        }
        cargarTalleres();
    }

    private void cargarTecnico() {
        binding.progress.setVisibility(View.VISIBLE);
        adminRepository.listarTecnicos(tallerId, new Callback<List<TecnicoEntity>>() {
            @Override
            public void onSuccess(List<TecnicoEntity> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                for (TecnicoEntity tecnico : result) {
                    if (tecnicoId.equals(tecnico.id)) {
                        if (tecnico.tallerId != null) {
                            tallerId = tecnico.tallerId;
                            mostrarTaller();
                        }
                        texto(binding.etNombre, tecnico.nombre);
                        texto(binding.etEmail, tecnico.email);
                        texto(binding.etTelefono, tecnico.telefono);
                        return;
                    }
                }
                snackbar("Técnico no encontrado");
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                snackbar(message);
            }
        });
    }

    private void cargarTalleres() {
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                talleres.clear();
                talleres.addAll(TalleresVisibles.de(requireContext(), result));
                mostrarTaller();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) {
                    return;
                }
                snackbar(message);
            }
        });
    }

    /** Pinta el nombre del taller elegido; si aun no llego la lista muestra el id. */
    private void mostrarTaller() {
        if (binding == null) {
            return;
        }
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
        if (!validar()) {
            return;
        }
        TecnicoRequestDto dto = new TecnicoRequestDto();
        dto.nombre = texto(binding.etNombre);
        dto.telefono = texto(binding.etTelefono);
        dto.tallerId = tallerId;
        if (tecnicoId == null) {
            dto.email = texto(binding.etEmail);
            dto.password = texto(binding.etPassword);
        } else if (!texto(binding.etPassword).isEmpty()) {
            dto.password = texto(binding.etPassword);
        }

        ocupado(true);
        Callback<TecnicoEntity> callback = new Callback<TecnicoEntity>() {
            @Override
            public void onSuccess(TecnicoEntity result) {
                salir(getString(R.string.cat_guardado));
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                ocupado(false);
                snackbar(message);
            }
        };
        if (tecnicoId == null) {
            adminRepository.crearTecnico(dto, callback);
        } else {
            adminRepository.actualizarTecnico(tecnicoId, dto, callback);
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
        if (tecnicoId == null) {
            if (AuthValidator.validarEmail(texto(binding.etEmail)) != null) {
                binding.tilEmail.setError(getString(R.string.cat_err_email));
                ok = false;
            }
        }

        binding.tilPassword.setError(null);
        String password = texto(binding.etPassword);
        boolean crear = tecnicoId == null;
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
        if (binding == null) {
            return;
        }
        binding.btnGuardar.setEnabled(!enCurso);
        binding.progress.setVisibility(enCurso ? View.VISIBLE : View.GONE);
    }

    private void salir(String mensaje) {
        if (!isAdded() || binding == null) {
            return;
        }
        ocupado(false);
        snackbar(mensaje);
        Navigation.findNavController(binding.getRoot()).navigateUp();
    }

    private void snackbar(String mensaje) {
        if (!isAdded()) {
            return;
        }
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
