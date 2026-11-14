package com.dramos.pits360.ui.admin;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.AdminCatalogoRepository;
import com.dramos.pits360.data.AdminCatalogoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.ServicioRepository;
import com.dramos.pits360.data.ServicioRepositoryImpl;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.util.CatalogoServicios;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.data.util.DropdownCatalogo;
import com.dramos.pits360.data.util.ImageOptimizer;
import com.dramos.pits360.databinding.FragmentServicioFormBinding;
import com.dramos.pits360.model.Servicio;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.List;

/** Alta/edicion de servicio de un taller. tallerId obligatorio; servicioId ausente = crear. */
public class ServicioFormFragment extends Fragment {

    private static final String ARG_TALLER_ID = "tallerId";
    private static final String ARG_SERVICIO_ID = "servicioId";
    private static final String ESTADO_FOTO = "foto";

    private final ActivityResultLauncher<String> fotoLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::onFotoElegida);

    private FragmentServicioFormBinding binding;
    private AdminCatalogoRepository adminRepository;
    private ServicioRepository servicioRepository;
    private String tallerId;
    private String servicioId;
    private File foto;
    private String fotoUrlActual;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentServicioFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext());
        servicioRepository = new ServicioRepositoryImpl(requireContext());
        Bundle args = getArguments();
        tallerId = args != null ? args.getString(ARG_TALLER_ID) : null;
        servicioId = args != null ? args.getString(ARG_SERVICIO_ID) : null;

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        binding.btnGuardar.setOnClickListener(v -> guardar());
        binding.btnElegirFoto.setOnClickListener(v -> fotoLauncher.launch("image/*"));
        prepararCategoria();

        if (savedInstanceState != null) {
            String ruta = savedInstanceState.getString(ESTADO_FOTO);
            if (ruta != null) {
                foto = new File(ruta);
                mostrarFoto(Uri.fromFile(foto).toString());
            }
        }

        if (servicioId == null) {
            binding.topAppBar.setTitle(R.string.cat_nuevo_servicio);
        } else {
            binding.topAppBar.setTitle(R.string.cat_editar_servicio);
            cargarServicio();
        }
    }

    private void onFotoElegida(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        File jpeg = ImageOptimizer.aJpeg(requireContext(), uri);
        if (jpeg == null) {
            snackbar(getString(R.string.cat_foto_error, ""));
            return;
        }
        foto = jpeg;
        mostrarFoto(Uri.fromFile(jpeg).toString());
    }

    /** Combo de categorias: mismo adapter que marcas/modelos del alta de vehiculo. */
    private void prepararCategoria() {
        if (!(binding.etCategoria instanceof AutoCompleteTextView)) {
            return;
        }
        AutoCompleteTextView campo = (AutoCompleteTextView) binding.etCategoria;
        campo.setThreshold(0);
        campo.setAdapter(DropdownCatalogo.adaptador(requireContext(),
                CatalogoServicios.CATEGORIAS, campo));
        campo.setOnClickListener(v -> campo.showDropDown());
        binding.tilCategoria.setEndIconOnClickListener(v -> campo.showDropDown());
    }

    private void mostrarFoto(String url) {
        ImagenRemota.cargar(binding.ivFotoPreview, url, R.drawable.img_fallback);
        binding.tvFoto.setText(R.string.cat_cambiar_foto);
    }

    private void cargarServicio() {
        binding.progress.setVisibility(View.VISIBLE);
        servicioRepository.getServicios(new Callback<List<Servicio>>() {
            @Override
            public void onSuccess(List<Servicio> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                for (Servicio servicio : result) {
                    if (servicioId.equals(servicio.id)) {
                        pintar(servicio);
                        return;
                    }
                }
                snackbar("Servicio no encontrado");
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

    private void pintar(Servicio servicio) {
        texto(binding.etNombre, servicio.nombre);
        texto(binding.etCategoria, CatalogoServicios.normalizar(servicio.categoria));
        texto(binding.etDescripcion, servicio.descripcion);
        texto(binding.etPrecio, String.valueOf(servicio.precio));
        texto(binding.etDuracion, String.valueOf(servicio.duracion));
        binding.swActivo.setChecked(servicio.activo);
        fotoUrlActual = servicio.fotoUrl;
        if (servicio.fotoUrl != null && !servicio.fotoUrl.isEmpty()) {
            ImagenRemota.cargar(binding.ivFotoPreview, CloudinaryUrls.paraDetalle(servicio.fotoUrl),
                    R.drawable.img_fallback);
            binding.tvFoto.setText(R.string.cat_cambiar_foto);
        }
    }

    private void guardar() {
        if (!validar()) {
            return;
        }
        ServicioEntity entity = new ServicioEntity();
        entity.id = servicioId;
        entity.tallerId = tallerId;
        entity.nombre = texto(binding.etNombre);
        entity.categoria = CatalogoServicios.normalizar(texto(binding.etCategoria));
        entity.descripcion = texto(binding.etDescripcion);
        entity.precio = numero(binding.etPrecio);
        entity.duracion = (int) numero(binding.etDuracion);
        entity.activo = binding.swActivo.isChecked();
        entity.fotoUrl = fotoUrlActual;

        ocupado(true);
        Callback<ServicioEntity> callback = new Callback<ServicioEntity>() {
            @Override
            public void onSuccess(ServicioEntity result) {
                servicioId = result.id;
                fotoUrlActual = result.fotoUrl;
                if (binding != null) {
                    binding.topAppBar.setTitle(R.string.cat_editar_servicio);
                }
                if (foto != null) {
                    subirFoto(result.id);
                } else {
                    salir(getString(R.string.cat_guardado));
                }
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
        if (servicioId == null) {
            adminRepository.crearServicio(entity, callback);
        } else {
            adminRepository.actualizarServicio(servicioId, entity, callback);
        }
    }

    private void subirFoto(String id) {
        adminRepository.subirFotoServicio(id, foto, new Callback<ServicioEntity>() {
            @Override
            public void onSuccess(ServicioEntity result) {
                salir(getString(R.string.cat_guardado));
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                ocupado(false);
                snackbar(getString(R.string.cat_foto_error, message));
            }
        });
    }

    private boolean validar() {
        boolean ok = true;
        ok = requerido(binding.tilNombre, binding.etNombre, R.string.cat_err_nombre) && ok;
        // La API rechaza el alta y el PUT con descripcion vacia (@NotBlank): era el 400 del editar.
        ok = requerido(binding.tilDescripcion, binding.etDescripcion, R.string.cat_err_descripcion) && ok;

        binding.tilPrecio.setError(null);
        if (numero(binding.etPrecio) <= 0) {
            binding.tilPrecio.setError(getString(R.string.cat_err_precio));
            ok = false;
        }

        binding.tilDuracion.setError(null);
        if (numero(binding.etDuracion) <= 0) {
            binding.tilDuracion.setError(getString(R.string.cat_err_duracion));
            ok = false;
        }
        return ok;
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
        binding.btnElegirFoto.setEnabled(!enCurso);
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

    private static double numero(EditText et) {
        try {
            return Double.parseDouble(texto(et));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (foto != null) {
            outState.putString(ESTADO_FOTO, foto.getAbsolutePath());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
