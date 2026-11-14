package com.dramos.pits360.ui.admin;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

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
import com.dramos.pits360.data.TallerRepository;
import com.dramos.pits360.data.TallerRepositoryImpl;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.data.util.ImageOptimizer;
import com.dramos.pits360.databinding.FragmentTallerFormBinding;
import com.dramos.pits360.model.Taller;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.util.List;

/** Alta/edicion de taller. tallerId en args = editar; ausente = crear. */
public class TallerFormFragment extends Fragment {

    private static final String ARG_TALLER_ID = "tallerId";
    private static final String ESTADO_FOTO = "foto";

    private final ActivityResultLauncher<String> fotoLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::onFotoElegida);

    private FragmentTallerFormBinding binding;
    private AdminCatalogoRepository adminRepository;
    private TallerRepository tallerRepository;
    private String tallerId;
    private File foto;
    private String fotoUrlActual;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTallerFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminCatalogoRepositoryImpl(requireContext());
        tallerRepository = new TallerRepositoryImpl(requireContext());
        Bundle args = getArguments();
        tallerId = args != null ? args.getString(ARG_TALLER_ID) : null;

        // Un admin scoped solo edita su taller: alta y otras sucursales quedan fuera.
        String propio = TalleresVisibles.propio(requireContext());
        if (propio != null && !propio.equals(tallerId)) {
            snackbar(getString(R.string.cat_solo_tu_taller));
            Navigation.findNavController(view).navigateUp();
            return;
        }

        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());
        binding.btnGuardar.setOnClickListener(v -> guardar());
        binding.btnElegirFoto.setOnClickListener(v -> fotoLauncher.launch("image/*"));
        binding.btnElegirUbicacion.setOnClickListener(v -> abrirPicker());
        binding.btnQuitarUbicacion.setOnClickListener(v -> {
            texto(binding.etLatitud, "");
            texto(binding.etLongitud, "");
            actualizarUbicacion();
        });
        getParentFragmentManager().setFragmentResultListener(
                UbicacionPickerFragment.RESULT_KEY, this, (clave, resultado) -> {
                    double lat = resultado.getDouble(UbicacionPickerFragment.RESULT_LAT);
                    double lng = resultado.getDouble(UbicacionPickerFragment.RESULT_LNG);
                    texto(binding.etLatitud, String.valueOf(lat));
                    texto(binding.etLongitud, String.valueOf(lng));
                    actualizarUbicacion();
                });
        actualizarUbicacion();

        if (savedInstanceState != null) {
            String ruta = savedInstanceState.getString(ESTADO_FOTO);
            if (ruta != null) {
                foto = new File(ruta);
                mostrarFoto(android.net.Uri.fromFile(foto).toString());
            }
        }

        if (tallerId == null) {
            binding.topAppBar.setTitle(R.string.cat_nuevo_taller);
        } else {
            binding.topAppBar.setTitle(R.string.cat_editar_taller);
            cargarTaller();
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

    private void mostrarFoto(String url) {
        ImagenRemota.cargar(binding.ivFotoPreview, url, R.drawable.img_fallback);
        binding.tvFoto.setText(R.string.cat_cambiar_foto);
    }

    private void cargarTaller() {
        binding.progress.setVisibility(View.VISIBLE);
        tallerRepository.getTalleres(new Callback<List<Taller>>() {
            @Override
            public void onSuccess(List<Taller> result) {
                if (!isAdded() || binding == null) {
                    return;
                }
                binding.progress.setVisibility(View.GONE);
                for (Taller taller : result) {
                    if (tallerId.equals(taller.id)) {
                        pintar(taller);
                        return;
                    }
                }
                snackbar("Taller no encontrado");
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

    private void pintar(Taller taller) {
        texto(binding.etNombre, taller.nombre);
        texto(binding.etDireccion, taller.direccion);
        texto(binding.etCiudad, taller.ciudad);
        texto(binding.etTelefono, taller.telefono);
        texto(binding.etRating, String.valueOf(taller.rating));
        texto(binding.etLatitud, String.valueOf(taller.latitud));
        texto(binding.etLongitud, String.valueOf(taller.longitud));
        texto(binding.etDescripcion, taller.descripcion);
        binding.swActivo.setChecked(taller.activo);
        actualizarUbicacion();
        fotoUrlActual = taller.fotoUrl;
        if (taller.fotoUrl != null && !taller.fotoUrl.isEmpty()) {
            ImagenRemota.cargar(binding.ivFotoPreview, CloudinaryUrls.paraDetalle(taller.fotoUrl),
                    R.drawable.img_fallback);
            binding.tvFoto.setText(R.string.cat_cambiar_foto);
        }
    }

    private void guardar() {
        if (!validar()) {
            return;
        }
        TallerEntity entity = new TallerEntity();
        entity.id = tallerId;
        entity.nombre = texto(binding.etNombre);
        entity.direccion = texto(binding.etDireccion);
        entity.ciudad = texto(binding.etCiudad);
        entity.telefono = texto(binding.etTelefono);
        entity.rating = numero(binding.etRating, 0);
        entity.latitud = numero(binding.etLatitud, 0);
        entity.longitud = numero(binding.etLongitud, 0);
        entity.descripcion = texto(binding.etDescripcion);
        entity.activo = binding.swActivo.isChecked();
        entity.fotoUrl = fotoUrlActual;

        ocupado(true);
        Callback<TallerEntity> callback = new Callback<TallerEntity>() {
            @Override
            public void onSuccess(TallerEntity result) {
                tallerId = result.id;
                fotoUrlActual = result.fotoUrl;
                if (binding != null) {
                    binding.topAppBar.setTitle(R.string.cat_editar_taller);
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
        if (tallerId == null) {
            adminRepository.crearTaller(entity, callback);
        } else {
            adminRepository.actualizarTaller(tallerId, entity, callback);
        }
    }

    private void subirFoto(String id) {
        adminRepository.subirFotoTaller(id, foto, new Callback<TallerEntity>() {
            @Override
            public void onSuccess(TallerEntity result) {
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
        ok = requerido(binding.tilDireccion, binding.etDireccion, R.string.cat_err_direccion) && ok;
        ok = requerido(binding.tilTelefono, binding.etTelefono, R.string.cat_err_telefono) && ok;

        String rating = texto(binding.etRating);
        binding.tilRating.setError(null);
        if (!rating.isEmpty() && numero(binding.etRating, -1) < 0) {
            binding.tilRating.setError(getString(R.string.cat_err_rating));
            ok = false;
        }
        ok = validarUbicacion() && ok;
        return ok;
    }

    private boolean validarUbicacion() {
        String la = texto(binding.etLatitud);
        String ln = texto(binding.etLongitud);
        if (la.isEmpty() || ln.isEmpty()) {
            errorUbicacion(getString(R.string.cat_ubicacion_error));
            abrirPicker();
            return false;
        }
        try {
            double lat = Double.parseDouble(la);
            double lng = Double.parseDouble(ln);
            if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            errorUbicacion(getString(R.string.cat_err_coordenada));
            return false;
        }
        errorUbicacion(null);
        return true;
    }

    private void errorUbicacion(@Nullable String mensaje) {
        if (binding == null) return;
        binding.tvUbicacionError.setText(mensaje);
        binding.tvUbicacionError.setVisibility(mensaje == null ? View.GONE : View.VISIBLE);
    }

    private void abrirPicker() {
        if (binding == null) return;
        UbicacionPickerFragment.nuevo(numero(binding.etLatitud, 0), numero(binding.etLongitud, 0))
                .show(getParentFragmentManager(), UbicacionPickerFragment.RESULT_KEY);
    }

    private void actualizarUbicacion() {
        if (binding == null) return;
        boolean tiene = !texto(binding.etLatitud).isEmpty()
                && !texto(binding.etLongitud).isEmpty()
                && !(numero(binding.etLatitud, 0) == 0 && numero(binding.etLongitud, 0) == 0);
        if (!tiene) {
            // 0,0 es "sin ubicacion" (dato viejo), no un punto real.
            texto(binding.etLatitud, "");
            texto(binding.etLongitud, "");
        }
        binding.tvUbicacionResumen.setText(tiene
                ? getString(R.string.cat_ubicacion_coords, texto(binding.etLatitud),
                texto(binding.etLongitud))
                : getString(R.string.cat_ubicacion_sin));
        binding.btnQuitarUbicacion.setVisibility(tiene ? View.VISIBLE : View.GONE);
        errorUbicacion(null);
    }

    private boolean requerido(com.google.android.material.textfield.TextInputLayout til,
                              android.widget.EditText et, int error) {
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
        binding.btnElegirUbicacion.setEnabled(!enCurso);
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

    private static String texto(android.widget.EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void texto(android.widget.EditText et, @Nullable String valor) {
        et.setText(valor != null ? valor : "");
    }

    private static double numero(android.widget.EditText et, double defecto) {
        try {
            return Double.parseDouble(texto(et));
        } catch (NumberFormatException e) {
            return defecto;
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
