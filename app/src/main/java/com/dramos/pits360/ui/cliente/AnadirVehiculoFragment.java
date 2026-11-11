package com.dramos.pits360.ui.cliente;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.FotoLocalStore;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.data.util.CatalogoVehiculos;
import com.dramos.pits360.data.util.Combustible;
import com.dramos.pits360.data.util.DropdownCatalogo;
import com.dramos.pits360.data.util.ValidacionPlaca;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.databinding.FragmentAnadirVehiculoBinding;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AnadirVehiculoFragment extends Fragment {

    private static final String TAG = "AnadirVehiculo";
    private static final long MAX_FOTO_BYTES = 5L * 1024 * 1024;

    // Placa SV (VMT/SERTRACEN): el formato vive en ValidacionPlaca (compartido con el detalle).
    private static final int PLACA_MAX = ValidacionPlaca.PLACA_MAX;

    // Photo Picker nativo (ActivityResultContracts.PickVisualMedia): sin
    // permisos de almacenamiento, backport de AndroidX disponible en API 24.
    private final androidx.activity.result.ActivityResultLauncher<PickVisualMediaRequest> fotoLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.PickVisualMedia(),
                    (ActivityResultCallback<Uri>) this::onFotoElegida);

    private FragmentAnadirVehiculoBinding binding;
    private VehiculoRepository vehiculoRepository;
    private AdjuntoRepository adjuntoRepository;
    private final ExecutorService miniaturaExecutor = Executors.newSingleThreadExecutor();

    private Uri fotoUri;
    private String fotoLocalPath;

    private static final String[] COLORES_VEHICULO = {
            "naranja", "gris", "oscuro", "azul", "rojo"};

    private int colorSeleccionado = 0;
    private String combustibleSeleccionado = Combustible.GASOLINA;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAnadirVehiculoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());

        this.vehiculoRepository = new VehiculoRepositoryImpl(requireContext());
        this.adjuntoRepository = new AdjuntoRepositoryImpl(requireContext());

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        binding.btnDescartar.setOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        binding.btnElegirFoto.setOnClickListener(v -> fotoLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        binding.btnQuitarFoto.setOnClickListener(v -> quitarFoto());

        binding.btnGuardar.setOnClickListener(v -> {
            if (validar()) {
                guardar(v);
            } else {
                enfocarPrimerError();
            }
        });

        // Tipo de combustible: seleccion unico (blueprint 416:2968, Gasolina preseleccionada)
        final View[] combustibles = {
                binding.chkGasolina, binding.chkDiesel, binding.chkElectrico, binding.chkHibrido};
        for (View pill : combustibles) {
            pill.setOnClickListener(v -> seleccionarCombustible(combustibles, v));
        }
        // Gasolina viene preseleccionada: el estado del codigo y el de la UI coinciden.
        seleccionarCombustible(combustibles, binding.chkGasolina);

        configurarPlaca();
        configurarVin();
        configurarCatalogo();
        configurarSelectorAnio();

        // Color del vehículo: seleccion unico (primer círculo preseleccionado)
        final View[] colores = {
                binding.colorOpcion1, binding.colorOpcion2, binding.colorOpcion3,
                binding.colorOpcion4, binding.colorOpcion5};
        for (View circulo : colores) {
            circulo.setOnClickListener(v -> seleccionarColor(colores, v));
        }
        seleccionarColor(colores, colores[0]);
    }

    // Foto ---------------------------------------------------------------

    private void onFotoElegida(Uri uri) {
        if (uri == null) {
            return;
        }
        Long tamano = tamanoUri(uri);
        if (tamano != null && tamano > MAX_FOTO_BYTES) {
            Toast.makeText(requireContext(), getString(R.string.anadir_err_foto_grande),
                    Toast.LENGTH_LONG).show();
            return;
        }
        fotoUri = uri;
        // Copia local inmediata: la foto no se pierde si no hay red.
        try {
            fotoLocalPath = FotoLocalStore.guardar(requireContext(), uri);
        } catch (Exception e) {
            fotoLocalPath = null;
        }
        binding.ivFotoIcono.setVisibility(View.GONE);
        binding.tvFotoTit.setVisibility(View.GONE);
        binding.tvFotoNota.setVisibility(View.GONE);
        binding.ivFotoPreview.setVisibility(View.VISIBLE);
        binding.btnQuitarFoto.setVisibility(View.VISIBLE);
        cargarMiniatura(uri);
    }

    private void quitarFoto() {
        fotoUri = null;
        fotoLocalPath = null;
        binding.ivFotoIcono.setVisibility(View.VISIBLE);
        binding.tvFotoTit.setVisibility(View.VISIBLE);
        binding.tvFotoNota.setVisibility(View.VISIBLE);
        binding.ivFotoPreview.setVisibility(View.GONE);
        binding.btnQuitarFoto.setVisibility(View.GONE);
        binding.ivFotoPreview.setImageBitmap(null);
    }

    private void cargarMiniatura(Uri uri) {
        miniaturaExecutor.execute(() -> {
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (java.io.InputStream in = requireContext().getContentResolver()
                        .openInputStream(uri)) {
                    BitmapFactory.decodeStream(in, null, bounds);
                }
                BitmapFactory.Options opciones = new BitmapFactory.Options();
                int mayor = Math.max(bounds.outWidth, bounds.outHeight);
                opciones.inSampleSize = mayor > 256 ? mayor / 256 : 1;
                Bitmap miniatura;
                try (java.io.InputStream in = requireContext().getContentResolver()
                        .openInputStream(uri)) {
                    miniatura = BitmapFactory.decodeStream(in, null, opciones);
                }
                Bitmap finalMiniatura = miniatura;
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (binding != null && fotoUri != null && fotoUri.equals(uri)) {
                            binding.ivFotoPreview.setImageBitmap(finalMiniatura);
                        }
                    });
                }
            } catch (Exception e) {
                Log.w(TAG, "Miniatura falló", e);
            }
        });
    }

    @Nullable
    private Long tamanoUri(Uri uri) {
        try (ParcelFileDescriptor pfd = requireContext().getContentResolver()
                .openFileDescriptor(uri, "r")) {
            return pfd.getStatSize();
        } catch (Exception e) {
            return null;
        }
    }

    // Guardar ------------------------------------------------------------

    private void guardar(View v) {
        binding.btnGuardar.setEnabled(false);
        binding.btnDescartar.setEnabled(false);
        binding.btnGuardar.setText(R.string.anadir_guardando);

        String placa = binding.etPlaca.getText().toString().trim();
        String marca = binding.etMarca.getText().toString().trim();
        String modelo = binding.etModelo.getText().toString().trim();
        String vin = texto(binding.etVin).toUpperCase(Locale.ROOT);
        int anio;
        int km;
        try {
            anio = Integer.parseInt(binding.etAnio.getText().toString().trim());
            km = Integer.parseInt(binding.etKilometraje.getText().toString().trim());
        } catch (NumberFormatException e) {
            // validar() ya lo filtra; si llegara aqui, no se cierra la pantalla.
            habilitarFormulario();
            return;
        }

        Vehiculo nuevo = new Vehiculo(null, placa, marca, modelo, anio, km);
        nuevo.combustible = combustibleSeleccionado;
        nuevo.vin = vin.isEmpty() ? null : vin;

        vehiculoRepository.crear(nuevo,
                new Callback<Vehiculo>() {
                    @Override
                    public void onSuccess(Vehiculo creado) {
                        Log.i(TAG, "POST /api/vehiculos OK id=" + creado.id);
                        if (creado.id != null) {
                            requireContext().getSharedPreferences("pits360_prefs", Context.MODE_PRIVATE)
                                    .edit()
                                    .putString("vehiculo_color_" + creado.id,
                                            COLORES_VEHICULO[colorSeleccionado])
                                    .apply();
                        }
                        // Guarda la copia local (funciona sin red).
                        if (fotoLocalPath != null) {
                            vehiculoRepository.actualizarFoto(creado.id, null, fotoLocalPath,
                                    new Callback<Vehiculo>() {
                                        @Override
                                        public void onSuccess(Vehiculo x) {
                                            if (fotoUri != null && SyncRepository.getInstance(requireContext()).isOnline()) {
                                                subirFoto(creado.id);
                                            } else {
                                                if (fotoUri != null) {
                                                    Toast.makeText(requireContext(),
                                                            "Sin conexión: la foto se sincronizará luego",
                                                            Toast.LENGTH_LONG).show();
                                                }
                                                salir();
                                            }
                                        }

                                        @Override
                                        public void onError(String m) {
                                            salir();
                                        }
                                    });
                        } else if (fotoUri != null && SyncRepository.getInstance(requireContext()).isOnline()) {
                            subirFoto(creado.id);
                        } else {
                            if (fotoUri != null) {
                                Toast.makeText(requireContext(),
                                        "Sin conexión: la foto se sincronizará luego",
                                        Toast.LENGTH_LONG).show();
                            }
                            salir();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        Log.e(TAG, "POST /api/vehiculos error: " + message);
                        habilitarFormulario();
                        Toast.makeText(requireContext(),
                                getString(R.string.anadir_error_guardar, message),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void subirFoto(String vehiculoId) {
        // uploaderId no se manda: backend lo deduce del JWT. El servidor solo
        // admite UNA foto por vehículo: subirla reemplaza la anterior.
        adjuntoRepository.subirAdjunto(fotoUri, "CLIENTE_VEHICULO", vehiculoId,
                null, null, new Callback<AdjuntoDto>() {
                    @Override
                    public void onSuccess(AdjuntoDto adjunto) {
                        Log.i(TAG, "POST /api/adjuntos OK adjuntoId=" + adjunto.adjuntoId
                                + " url=" + adjunto.url);
                        vehiculoRepository.actualizarFoto(vehiculoId, adjunto.url, fotoLocalPath,
                                new Callback<Vehiculo>() {
                                    @Override
                                    public void onSuccess(Vehiculo x) { salir(); }

                                    @Override
                                    public void onError(String m) { salir(); }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        Log.e(TAG, "POST /api/adjuntos error: " + message);
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(),
                                getString(R.string.anadir_ok_foto_fallo),
                                Toast.LENGTH_LONG).show();
                        salir();
                    }
                });
    }

    private void salir() {
        if (!isAdded()) return;
        // Volver al Garaje: al reconstruirse carga el listado real y muestra el nuevo vehículo
        Navigation.findNavController(binding.getRoot()).popBackStack();
    }

    private void habilitarFormulario() {
        if (binding == null) return;
        binding.btnGuardar.setEnabled(true);
        binding.btnDescartar.setEnabled(true);
        binding.btnGuardar.setText(R.string.anadir_guardar);
    }

    // Combustible y validación (sin cambios funcionales) -------------------

    private void seleccionarColor(View[] circulos, View elegido) {
        for (int i = 0; i < circulos.length; i++) {
            boolean on = circulos[i] == elegido;
            android.view.ViewGroup grupo = (android.view.ViewGroup) circulos[i];
            android.view.View check = grupo.getChildAt(0);
            check.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) {
                colorSeleccionado = i;
            }
        }
    }

    private void seleccionarCombustible(View[] pills, View elegido) {
        final String[] valores = {Combustible.GASOLINA, Combustible.DIESEL,
                Combustible.ELECTRICO, Combustible.HIBRIDO};
        for (int i = 0; i < pills.length; i++) {
            View pill = pills[i];
            boolean on = pill == elegido;
            if (on && i < valores.length) {
                combustibleSeleccionado = valores[i];
            }
            pill.setBackgroundTintList(ContextCompat.getColorStateList(
                    requireContext(), on ? R.color.action_primary : R.color.bg_surface));
            android.view.ViewGroup grupo = (android.view.ViewGroup) pill;
            android.widget.ImageView icono = (android.widget.ImageView) grupo.getChildAt(0);
            android.widget.TextView texto = (android.widget.TextView) grupo.getChildAt(1);
            icono.setImageTintList(ContextCompat.getColorStateList(
                    requireContext(), on ? R.color.text_on_action : R.color.text_muted));
            texto.setTextColor(ContextCompat.getColor(requireContext(),
                    on ? R.color.text_on_action : R.color.text_muted));
            texto.setTypeface(null, on ? android.graphics.Typeface.BOLD
                    : android.graphics.Typeface.NORMAL);
        }
    }

    // Catálogo, placa, VIN y año ------------------------------------------

    private void configurarCatalogo() {
        binding.etMarca.setThreshold(0);
        binding.etModelo.setThreshold(0);
        aplicarMarcas();
        aplicarModelos("");
        binding.etMarca.setOnClickListener(v -> {
            aplicarMarcas();
            binding.etMarca.showDropDown();
        });
        binding.etModelo.setOnClickListener(v -> {
            aplicarModelos(texto(binding.etMarca));
            binding.etModelo.showDropDown();
        });
        binding.etMarca.setOnItemClickListener((parent, view, position, id) -> {
            String marca = String.valueOf(parent.getItemAtPosition(position));
            aplicarModelos(marca);
            // Solo se limpia si el modelo escrito no pertenece a la marca elegida.
            String modelo = texto(binding.etModelo);
            if (!modelo.isEmpty() && !CatalogoVehiculos.modelos(marca).contains(modelo)) {
                binding.etModelo.setText("");
            }
        });
        binding.etMarca.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                aplicarModelos(s == null ? "" : s.toString());
            }
        });
    }

    /** Tap en marca: lista COMPLETA de las 20 marcas, aunque ya haya texto escrito. */
    private void aplicarMarcas() {
        binding.etMarca.setAdapter(nuevoAdapter(CatalogoVehiculos.marcas(), binding.etMarca));
    }

    /** Modelos de la marca elegida; marca desconocida -> lista plana. Texto libre permitido. */
    private void aplicarModelos(String marca) {
        binding.etModelo.setAdapter(nuevoAdapter(CatalogoVehiculos.modelos(marca), binding.etModelo));
    }

    private ArrayAdapter<String> nuevoAdapter(java.util.List<String> items, AutoCompleteTextView campo) {
        return DropdownCatalogo.adaptador(requireContext(), items, campo);
    }

    private void configurarSelectorAnio() {
        View.OnClickListener abrir = v -> {
            int actual = Calendar.getInstance().get(Calendar.YEAR);
            String[] anios = new String[actual - 1990 + 1];
            for (int i = 0; i < anios.length; i++) anios[i] = String.valueOf(actual - i);
            binding.etAnio.setAdapter(nuevoAdapter(java.util.Arrays.asList(anios), binding.etAnio));
            binding.etAnio.showDropDown();
        };
        binding.etAnio.setOnClickListener(abrir);
        binding.tilAnio.setEndIconOnClickListener(abrir);
        binding.etAnio.setOnItemClickListener((parent, view, position, id) -> binding.tilAnio.setError(null));
    }

    /** Placa SV: solo A-Z, 0-9 y guion, en mayusculas. El formato se valida al guardar. */
    private void configurarPlaca() {
        // setFilters reemplaza los filtros del XML: se repite el maxLength.
        binding.etPlaca.setFilters(new InputFilter[]{
                new InputFilter.AllCaps(),
                (source, start, end, dest, dstart, dend) -> {
                    for (int i = start; i < end; i++) {
                        char c = source.charAt(i);
                        boolean valido = (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '-';
                        if (!valido) {
                            return "";
                        }
                    }
                    return null;
                },
                new InputFilter.LengthFilter(PLACA_MAX)});
    }

    private void configurarVin() {
        // setFilters reemplaza los filtros del XML: se repite el maxLength.
        binding.etVin.setFilters(new InputFilter[]{
                new InputFilter.AllCaps(), new InputFilter.LengthFilter(17)});
        binding.tilVin.setEndIconOnClickListener(v -> copiarVin());
    }

    /** Icono de copiar del VIN: al portapapeles con label "VIN". */
    private void copiarVin() {
        String vin = texto(binding.etVin).toUpperCase(Locale.ROOT);
        if (vin.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.anadir_vin_vacio,
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager portapapeles = (ClipboardManager)
                requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (portapapeles == null) return;
        portapapeles.setPrimaryClip(ClipData.newPlainText("VIN", vin));
        Snackbar.make(binding.getRoot(), R.string.anadir_vin_copiado,
                Snackbar.LENGTH_SHORT).show();
    }

    /** Errores fuera del viewport: foco y scroll al primer campo marcado. */
    private void enfocarPrimerError() {
        TextInputLayout[] campos = {binding.tilPlaca, binding.tilVin, binding.tilMarca,
                binding.tilModelo, binding.tilAnio, binding.tilKilometraje};
        for (TextInputLayout til : campos) {
            if (til.getError() == null) continue;
            if (til.getEditText() != null) til.getEditText().requestFocus();
            binding.scrollForm.smoothScrollTo(0, til.getTop());
            break;
        }
        Snackbar.make(binding.getRoot(), R.string.anadir_revisa_campos,
                Snackbar.LENGTH_SHORT).show();
    }

    private static String texto(android.widget.EditText et) {
        return et != null && et.getText() != null ? et.getText().toString().trim() : "";
    }

    private boolean validar() {
        boolean ok = true;

        String placa = binding.etPlaca.getText() != null ? binding.etPlaca.getText().toString().trim() : "";
        if (placa.isEmpty()) {
            binding.tilPlaca.setError(getString(R.string.anadir_err_placa));
            ok = false;
        } else if (!ValidacionPlaca.esValida(placa)) {
            binding.tilPlaca.setError(ValidacionPlaca.mensajeError(requireContext()));
            ok = false;
        } else {
            binding.tilPlaca.setError(null);
        }

        String vin = texto(binding.etVin).toUpperCase(Locale.ROOT);
        if (!vin.isEmpty() && !vin.matches("^[A-HJ-NPR-Z0-9]{17}$")) {
            binding.tilVin.setError(getString(R.string.anadir_err_vin));
            ok = false;
        } else {
            binding.tilVin.setError(null);
        }

        String marca = binding.etMarca.getText() != null ? binding.etMarca.getText().toString().trim() : "";
        if (marca.isEmpty()) {
            binding.tilMarca.setError(getString(R.string.anadir_err_marca));
            ok = false;
        } else {
            binding.tilMarca.setError(null);
        }

        String modelo = binding.etModelo.getText() != null ? binding.etModelo.getText().toString().trim() : "";
        if (modelo.isEmpty()) {
            binding.tilModelo.setError(getString(R.string.anadir_err_modelo));
            ok = false;
        } else {
            binding.tilModelo.setError(null);
        }

        String anio = binding.etAnio.getText() != null ? binding.etAnio.getText().toString().trim() : "";
        if (anio.isEmpty()) {
            binding.tilAnio.setError(getString(R.string.anadir_err_anio));
            ok = false;
        } else {
            try {
                Integer.parseInt(anio);
                binding.tilAnio.setError(null);
            } catch (NumberFormatException e) {
                binding.tilAnio.setError(getString(R.string.anadir_err_anio_numero));
                ok = false;
            }
        }

        String km = binding.etKilometraje.getText() != null ? binding.etKilometraje.getText().toString().trim() : "";
        if (km.isEmpty()) {
            binding.tilKilometraje.setError(getString(R.string.anadir_err_km));
            ok = false;
        } else {
            try {
                Integer.parseInt(km);
                binding.tilKilometraje.setError(null);
            } catch (NumberFormatException e) {
                binding.tilKilometraje.setError(getString(R.string.anadir_err_km_numero));
                ok = false;
            }
        }

        return ok;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        miniaturaExecutor.shutdown();
    }
}
