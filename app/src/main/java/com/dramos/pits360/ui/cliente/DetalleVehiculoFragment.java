package com.dramos.pits360.ui.cliente;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.AdjuntoRepository;
import com.dramos.pits360.data.AdjuntoRepositoryImpl;
import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.FotoLocalStore;
import com.dramos.pits360.data.OrdenRepository;
import com.dramos.pits360.data.OrdenRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.data.api.dto.AdjuntoDto;
import com.dramos.pits360.data.entity.VehiculoEntity;
import com.dramos.pits360.data.sync.SyncRepository;
import com.dramos.pits360.data.util.AdjuntoUrlRepo;
import com.dramos.pits360.data.util.CatalogoVehiculos;
import com.dramos.pits360.data.util.CloudinaryUrls;
import com.dramos.pits360.data.util.Combustible;
import com.dramos.pits360.data.util.DropdownCatalogo;
import com.dramos.pits360.data.util.ValidacionPlaca;
import com.dramos.pits360.databinding.FragmentDetalleVehiculoBinding;
import com.dramos.pits360.model.Orden;
import com.dramos.pits360.model.Vehiculo;
import com.dramos.pits360.ui.Pits360Ui;
import com.dramos.pits360.ui.cliente.adapter.VehiculoAdapter;
import com.dramos.pits360.ui.common.Cargando;
import com.dramos.pits360.ui.common.FichaTecnicaPdf;
import com.dramos.pits360.ui.widget.ImagenRemota;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetalleVehiculoFragment extends Fragment {

    private static final String TAG = "DetalleVehiculo";
    private static final String CATEGORIA_FOTO = "CLIENTE_VEHICULO";

    private FragmentDetalleVehiculoBinding binding;
    private VehiculoRepositoryImpl vehiculoRepository;
    private OrdenRepository ordenRepository;
    private Context appContext;
    private Vehiculo vehiculoActual;
    private String fotoUrl;
    private String fotoLocalPath;
    /** Ultimo historial cargado: lo usa la ficha PDF sin repetir la peticion. */
    private List<Orden> ordenesActuales = new ArrayList<>();
    private final ExecutorService fotoExecutor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    // Picker de foto: GetContent con filtro image/* (sin permisos de almacenamiento).
    private final ActivityResultLauncher<String> fotoLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(),
                    this::onFotoElegida);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentDetalleVehiculoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Pits360Ui.onBellClicked(binding.topAppBar, binding.getRoot());
        appContext = requireContext().getApplicationContext();
        vehiculoRepository = new VehiculoRepositoryImpl(appContext);
        ordenRepository = new OrdenRepositoryImpl(appContext);

        binding.topAppBar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).popBackStack());

        click(R.id.btn_editar, v -> abrirEdicion());
        click(R.id.btn_cancelar, v -> cerrarEdicion());
        click(R.id.btn_guardar, v -> guardarEdicion());
        click(R.id.btn_eliminar, v -> confirmarEliminar());
        click(R.id.btn_actualizar_km, v -> abrirKm());
        click(R.id.btn_km_ok, v -> guardarKm());
        click(R.id.btn_km_cancel, v -> cerrarKm());
        click(R.id.btn_cambiar_foto, v -> fotoLauncher.launch("image/*"));
        click(R.id.btn_descargar, v -> descargarFicha());
        click(R.id.btn_agendar, v -> {
            Bundle args = new Bundle();
            args.putString("vehiculoId", getArguments() != null
                    ? getArguments().getString("vehiculoId") : null);
            Navigation.findNavController(v)
                    .navigate(R.id.action_detalleVehiculoFragment_to_reservaPaso1Fragment, args);
        });

        configurarCombos();

        Cargando.tarjeta(binding.boxLoading);
        binding.boxContent.setVisibility(View.GONE);

        String vehiculoId = getArguments() != null ? getArguments().getString("vehiculoId") : null;
        if (vehiculoId == null) {
            mostrarCargando(false);
            return;
        }
        vehiculoRepository.getVehiculoEntity(vehiculoId, new Callback<VehiculoEntity>() {
            @Override
            public void onSuccess(VehiculoEntity result) {
                if (!isAdded() || binding == null) return;
                mostrarCargando(false);
                vehiculoActual = new Vehiculo(result.id, result.placa, result.marca,
                        result.modelo, result.anio, result.kilometraje);
                vehiculoActual.combustible = result.combustible;
                vehiculoActual.vin = result.vin;
                fotoUrl = result.fotoUrl;
                fotoLocalPath = result.fotoLocalPath;
                pintarVehiculo(vehiculoActual);
                cargarFoto(vehiculoId);
                cargarHistorial(vehiculoId);
            }

            @Override
            public void onError(String message) {
                if (binding != null) mostrarCargando(false);
                // Vehículo no encontrado: se muestran los datos de la ficha mock
            }
        });
    }

    /** Skeleton solo en el primer load: Room responde enseguida y ocupa el mismo alto. */
    private void mostrarCargando(boolean cargando) {
        if (binding == null) return;
        if (cargando) {
            binding.boxContent.setVisibility(View.GONE);
            Cargando.tarjeta(binding.boxLoading);
        } else {
            Cargando.listo(binding.boxLoading);
            binding.boxContent.setVisibility(View.VISIBLE);
        }
    }

    // Pintar --------------------------------------------------------------

    private void pintarVehiculo(Vehiculo v) {
        setTexto(R.id.tv_kilometraje, String.format("%,d km", v.kilometraje));
        setTexto(R.id.tv_km_valor, String.format("%,d", v.kilometraje));
        setTexto(R.id.tv_marca, v.marca);
        setTexto(R.id.tv_modelo, v.modelo);
        setTexto(R.id.tv_anio_valor, String.valueOf(v.anio));
        setTexto(R.id.tv_placa, v.placa);
        String vin = v.vin == null || v.vin.trim().isEmpty()
                ? getString(R.string.detalle_vin_no_registrado) : v.vin.trim();
        setTexto(R.id.tv_vin, vin);

        String combustible = Combustible.etiqueta(v.combustible);
        mostrar(R.id.lo_combustible, combustible == null ? View.GONE : View.VISIBLE);
        if (combustible != null) setTexto(R.id.tv_combustible, combustible);
        setTexto(R.id.tv_motor_valor, combustible == null
                ? getString(R.string.detalle_vin_no_registrado) : combustible);
    }

    /** Historial real y ultimo registro: sin dato se ocultan (nunca un valor fijo). */
    private void cargarHistorial(String vehiculoId) {
        if (ordenRepository == null) return;
        ordenRepository.getOrdenesByVehiculo(vehiculoId, new Callback<List<Orden>>() {
            @Override
            public void onSuccess(List<Orden> result) {
                if (!isAdded() || binding == null) return;
                ordenesActuales = result == null ? new ArrayList<>() : new ArrayList<>(result);
                pintarHistorial(result == null ? 0 : result.size());
                pintarUltimoRegistro(masReciente(result));
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || binding == null) return;
                // Sin red ni copia en Room: se ocultan el badge y el ultimo registro.
                ordenesActuales = new ArrayList<>();
                pintarHistorial(0);
                pintarUltimoRegistro(null);
            }
        });
    }

    /** La orden mas reciente por fecha (formato ISO comparable del modelo Orden). */
    private static String masReciente(List<Orden> ordenes) {
        String ultima = null;
        if (ordenes == null) return null;
        for (Orden o : ordenes) {
            if (o == null || o.fecha == null || o.fecha.trim().isEmpty()) continue;
            if (ultima == null || o.fecha.compareTo(ultima) > 0) ultima = o.fecha;
        }
        return ultima;
    }

    private void pintarUltimoRegistro(String fecha) {
        mostrar(R.id.layout_km_sync, fecha == null ? View.GONE : View.VISIBLE);
        if (fecha != null) setTexto(R.id.tv_km_sync_val, fecha);
    }

    private void pintarHistorial(int total) {
        TextView badge = vista(R.id.tv_hist_cont);
        if (badge == null) return;
        badge.setText(String.valueOf(total));
        badge.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
    }

    // Ficha tecnica PDF ---------------------------------------------------

    /** Genera el PDF en segundo plano (IO) y lo abre al terminar. */
    private void descargarFicha() {
        if (vehiculoActual == null || binding == null) {
            toast(getString(R.string.ficha_error));
            return;
        }
        final Vehiculo vehiculo = vehiculoActual;
        final List<Orden> ordenes = new ArrayList<>(ordenesActuales);
        binding.btnDescargar.setEnabled(false);
        binding.btnDescargar.setText(R.string.ficha_generando);
        fotoExecutor.execute(() -> {
            try {
                FichaTecnicaPdf.Resultado resultado =
                        FichaTecnicaPdf.generar(appContext, vehiculo, ordenes);
                post(() -> {
                    if (!isAdded() || binding == null) return;
                    restaurarBotonFicha();
                    snackbar(getString(R.string.ficha_guardada, resultado.ruta), resultado.uri);
                    abrirPdf(resultado.uri);
                });
            } catch (Exception e) {
                Log.w(TAG, "No se pudo generar la ficha: " + e.getMessage());
                post(() -> {
                    if (!isAdded() || binding == null) return;
                    restaurarBotonFicha();
                    snackbar(getString(R.string.ficha_error), null);
                });
            }
        });
    }

    private void restaurarBotonFicha() {
        if (binding == null) return;
        binding.btnDescargar.setEnabled(true);
        binding.btnDescargar.setText(R.string.detalle_descargar);
    }

    private void snackbar(String mensaje, @Nullable Uri uri) {
        if (!isAdded() || binding == null) return;
        Snackbar barra = Snackbar.make(binding.getRoot(), mensaje, Snackbar.LENGTH_LONG);
        if (uri != null) {
            barra.setAction(R.string.ficha_compartir, v -> compartirPdf(uri));
        }
        barra.show();
    }

    /** Sin visor de PDF instalado se ofrece compartir el archivo. */
    private void abrirPdf(Uri uri) {
        Intent ver = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(ver);
        } catch (ActivityNotFoundException e) {
            compartirPdf(uri);
        }
    }

    private void compartirPdf(Uri uri) {
        Intent compartir = new Intent(Intent.ACTION_SEND)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(compartir, getString(R.string.ficha_compartir)));
    }

    // Editar ficha (inline) ------------------------------------------------

    /** Mismos combos que el alta: catalogo de marca/modelo y anio actual->1990. */
    private void configurarCombos() {
        final AutoCompleteTextView etMarca = vista(R.id.et_marca);
        final AutoCompleteTextView etModelo = vista(R.id.et_modelo);
        final AutoCompleteTextView etAnio = vista(R.id.et_anio);
        if (etMarca == null || etModelo == null || etAnio == null) return;
        etMarca.setThreshold(0);
        etModelo.setThreshold(0);
        aplicarMarcas(etMarca);
        aplicarModelos(etModelo, "");

        etMarca.setOnClickListener(v -> {
            aplicarMarcas(etMarca);
            etMarca.showDropDown();
        });
        etModelo.setOnClickListener(v -> {
            aplicarModelos(etModelo, texto(etMarca));
            etModelo.showDropDown();
        });
        etMarca.setOnItemClickListener((parent, view, position, id) -> {
            String marca = String.valueOf(parent.getItemAtPosition(position));
            aplicarModelos(etModelo, marca);
            // Solo se limpia si el modelo escrito no pertenece a la marca elegida.
            String modelo = texto(etModelo);
            if (!modelo.isEmpty() && !CatalogoVehiculos.modelos(marca).contains(modelo)) {
                etModelo.setText("");
            }
            error(R.id.til_marca, null);
        });
        etMarca.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                aplicarModelos(etModelo, s == null ? "" : s.toString());
            }
        });

        View.OnClickListener abrirAnios = v -> {
            int actual = Calendar.getInstance().get(Calendar.YEAR);
            String[] anios = new String[actual - 1990 + 1];
            for (int i = 0; i < anios.length; i++) anios[i] = String.valueOf(actual - i);
            etAnio.setAdapter(DropdownCatalogo.adaptador(appContext, Arrays.asList(anios), etAnio));
            etAnio.showDropDown();
        };
        etAnio.setOnClickListener(abrirAnios);
        etAnio.setOnItemClickListener((parent, view, position, id) -> error(R.id.til_anio, null));
        TextInputLayout tilAnio = vista(R.id.til_anio);
        if (tilAnio != null) tilAnio.setEndIconOnClickListener(abrirAnios);
    }

    private void aplicarMarcas(AutoCompleteTextView campo) {
        campo.setAdapter(DropdownCatalogo.adaptador(appContext, CatalogoVehiculos.marcas(), campo));
    }

    private void aplicarModelos(AutoCompleteTextView campo, String marca) {
        campo.setAdapter(DropdownCatalogo.adaptador(appContext, CatalogoVehiculos.modelos(marca), campo));
    }

    private void abrirEdicion() {
        if (vehiculoActual == null) {
            toast("Vehículo no cargado");
            return;
        }
        EditText etMarca = vista(R.id.et_marca);
        EditText etModelo = vista(R.id.et_modelo);
        EditText etAnio = vista(R.id.et_anio);
        EditText etPlaca = vista(R.id.et_placa);
        if (etMarca == null || etModelo == null || etAnio == null) return;
        error(R.id.til_marca, null);
        error(R.id.til_modelo, null);
        error(R.id.til_anio, null);
        error(R.id.til_placa, null);
        etMarca.setText(vehiculoActual.marca);
        etModelo.setText(vehiculoActual.modelo);
        etAnio.setText(String.valueOf(vehiculoActual.anio));
        if (etPlaca != null) etPlaca.setText(vehiculoActual.placa);
        mostrar(R.id.layout_ficha_view, View.GONE);
        mostrar(R.id.layout_ficha_edit, View.VISIBLE);
    }

    private void cerrarEdicion() {
        mostrar(R.id.layout_ficha_edit, View.GONE);
        mostrar(R.id.layout_ficha_view, View.VISIBLE);
    }

    private void guardarEdicion() {
        if (vehiculoActual == null) {
            toast("Vehículo no cargado");
            return;
        }
        String marca = texto(vista(R.id.et_marca));
        String modelo = texto(vista(R.id.et_modelo));
        if (marca.isEmpty() || modelo.isEmpty()) {
            toast("Marca y modelo son obligatorios");
            return;
        }
        int anio;
        try {
            anio = Integer.parseInt(texto(vista(R.id.et_anio)));
        } catch (NumberFormatException e) {
            error(R.id.til_anio, getString(R.string.anadir_err_anio_numero));
            return;
        }
        // El kilometraje se edita en su propio campo inline: la ficha no lo cambia.
        EditText etPlaca = vista(R.id.et_placa);
        String placa = etPlaca != null ? texto(etPlaca) : vehiculoActual.placa;
        if (!ValidacionPlaca.esValida(placa)) {
            error(R.id.til_placa, placa.isEmpty()
                    ? getString(R.string.anadir_err_placa)
                    : ValidacionPlaca.mensajeError(requireContext()));
            return;
        }
        guardarVehiculo(marca, modelo, anio, vehiculoActual.kilometraje, placa, false);
    }

    private void guardarVehiculo(String marca, String modelo, int anio, int km, String placa,
                                  boolean soloKm) {
        Vehiculo editado = new Vehiculo(vehiculoActual.id, placa, marca, modelo, anio, km);
        // La ficha no edita estos campos: se conservan los de la fila.
        editado.combustible = vehiculoActual.combustible;
        editado.vin = vehiculoActual.vin;
        vehiculoRepository.actualizar(editado, new Callback<Vehiculo>() {
            @Override
            public void onSuccess(Vehiculo result) {
                if (!isAdded() || binding == null) return;
                vehiculoActual = result;
                pintarVehiculo(result);
                if (soloKm) cerrarKm(); else cerrarEdicion();
                toast("Vehículo actualizado");
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                // La escritura local ya ocurrio: se repinta desde Room.
                recargarVehiculo();
                if (soloKm) cerrarKm(); else cerrarEdicion();
                toast(message);
            }
        });
    }

    /** Relee la fila de Room y repinta (el guardado local siempre ocurre). */
    private void recargarVehiculo() {
        if (vehiculoActual == null) return;
        vehiculoRepository.getVehiculoEntity(vehiculoActual.id, new Callback<VehiculoEntity>() {
            @Override
            public void onSuccess(VehiculoEntity result) {
                if (!isAdded() || binding == null) return;
                vehiculoActual = new Vehiculo(result.id, result.placa, result.marca,
                        result.modelo, result.anio, result.kilometraje);
                vehiculoActual.combustible = result.combustible;
                vehiculoActual.vin = result.vin;
                pintarVehiculo(vehiculoActual);
            }

            @Override
            public void onError(String message) {
                // Sin fila en Room: se deja la vista como esta.
            }
        });
    }

    // Editar kilometraje (inline) -----------------------------------------

    private void abrirKm() {
        if (vehiculoActual == null) {
            toast("Vehículo no cargado");
            return;
        }
        EditText etKm = vista(R.id.et_km_inline);
        if (etKm == null) return;
        etKm.setText(String.valueOf(vehiculoActual.kilometraje));
        mostrar(R.id.layout_km_edit, View.VISIBLE);
        // El valor se sustituye por el campo de edicion.
        mostrar(R.id.layout_km_valor, View.GONE);
    }

    private void cerrarKm() {
        mostrar(R.id.layout_km_edit, View.GONE);
        mostrar(R.id.layout_km_valor, View.VISIBLE);
    }

    private void guardarKm() {
        if (vehiculoActual == null) {
            toast("Vehículo no cargado");
            return;
        }
        int km;
        try {
            // Acepta "45,000" y "45.000".
            km = Integer.parseInt(texto(vista(R.id.et_km_inline)).replace(",", "").replace(".", "").trim());
        } catch (NumberFormatException e) {
            toast("El kilometraje debe ser un número");
            return;
        }
        guardarVehiculo(vehiculoActual.marca, vehiculoActual.modelo, vehiculoActual.anio,
                km, vehiculoActual.placa, true);
    }

    // Eliminar ------------------------------------------------------------

    private void confirmarEliminar() {
        if (vehiculoActual == null) {
            toast("Vehículo no cargado");
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.catalogo_eliminar)
                .setMessage("¿Eliminar " + vehiculoActual.marca + " " + vehiculoActual.modelo
                        + " (" + vehiculoActual.placa + ")?")
                .setPositiveButton(R.string.catalogo_eliminar, (dialog, which) -> eliminar())
                .setNegativeButton(R.string.adm6_dialogo_cancelar, null)
                .show();
    }

    private void eliminar() {
        final String id = vehiculoActual.id;
        final String rutaLocal = fotoLocalPath;
        vehiculoRepository.eliminar(id, new Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (!isAdded() || binding == null) return;
                FotoLocalStore.borrar(rutaLocal);
                toast("Vehículo eliminado");
                Navigation.findNavController(binding.getRoot()).popBackStack();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                toast(message);
            }
        });
    }

    // Foto ----------------------------------------------------------------

    /** Prioridad: foto local (offline) > url remota guardada > adjunto de la API. */
    private void cargarFoto(String vehiculoId) {
        ImageView iv = vista(R.id.iv_foto);
        if (iv == null) return;
        // Fallback/skeleton mientras se resuelve la foto real (local, remota o adjunto).
        // Con copia local no se lanza la remota: la local manda (offline).
        ImagenRemota.cargar(iv, fotoLocalPath == null ? CloudinaryUrls.paraDetalle(fotoUrl) : null,
                R.drawable.img_fallback);
        if (fotoLocalPath != null) {
            mostrarFotoLocal(fotoLocalPath);
            return;
        }
        if (fotoUrl != null) {
            mostrarFotoRemota(fotoUrl);
            return;
        }
        mostrarAdjunto(vehiculoId);
    }

    private void onFotoElegida(Uri uri) {
        if (uri == null || vehiculoActual == null) return;
        final String id = vehiculoActual.id;
        final String rutaPrevia = fotoLocalPath;
        fotoExecutor.execute(() -> {
            String ruta = FotoLocalStore.guardar(appContext, uri);
            if (ruta == null) {
                post(() -> toast("No se pudo guardar la foto"));
                return;
            }
            // Primero la ruta local: la imagen existe aunque no haya red.
            vehiculoRepository.actualizarFoto(id, null, ruta, new Callback<Vehiculo>() {
                @Override
                public void onSuccess(Vehiculo result) {
                    post(() -> {
                        fotoLocalPath = ruta;
                        VehiculoAdapter.fotoCache.remove(id);
                        AdjuntoUrlRepo.invalidar(id);
                        mostrarFotoLocal(ruta);
                        if (rutaPrevia != null && !rutaPrevia.equals(ruta)) {
                            FotoLocalStore.borrar(rutaPrevia);
                        }
                    });
                    subirFotoRemota(id, ruta);
                }

                @Override
                public void onError(String message) {
                    post(() -> toast(message));
                }
            });
        });
    }

    /** Con red, la foto local sube al API y la url devuelta se guarda en Room. */
    private void subirFotoRemota(String id, String ruta) {
        if (!SyncRepository.getInstance(appContext).isOnline()) {
            // Sin red: queda solo la ruta local.
            // shortcut: el SyncWorker no sube binarios; se reintenta al volver a esta pantalla.
            return;
        }
        AdjuntoRepository repo = new AdjuntoRepositoryImpl(appContext);
        repo.subirAdjunto(Uri.fromFile(new File(ruta)), CATEGORIA_FOTO, id, null, null,
                new Callback<AdjuntoDto>() {
                    @Override
                    public void onSuccess(AdjuntoDto adjunto) {
                        if (adjunto == null || adjunto.url == null || adjunto.url.isEmpty()) return;
                        vehiculoRepository.actualizarFoto(id, adjunto.url, null,
                                new Callback<Vehiculo>() {
                                    @Override
                                    public void onSuccess(Vehiculo result) {
                                        post(() -> {
                                            fotoUrl = adjunto.url;
                                            AdjuntoUrlRepo.invalidar(id);
                                        });
                                    }

                                    @Override
                                    public void onError(String message) {
                                        Log.w(TAG, "No se pudo registrar la url de la foto: " + message);
                                    }
                                });
                    }

                    @Override
                    public void onError(String message) {
                        // La foto local sigue guardada: se reintenta al sincronizar.
                        Log.w(TAG, "No se pudo subir la foto: " + message);
                    }
                });
    }

    private void mostrarFotoLocal(String ruta) {
        fotoExecutor.execute(() -> {
            Bitmap bmp = FotoLocalStore.leer(ruta);
            if (bmp == null) return;
            cacheFoto(bmp);
            post(() -> {
                ImageView iv = vista(R.id.iv_foto);
                if (iv != null) iv.setImageBitmap(bmp);
            });
        });
    }

    private void mostrarFotoRemota(String url) {
        post(() -> {
            ImageView iv = vista(R.id.iv_foto);
            if (iv != null) {
                ImagenRemota.cargar(iv, CloudinaryUrls.paraDetalle(url), R.drawable.img_fallback);
            }
        });
    }

    /** Misma URL canonica que la lista: el JSON y la imagen ya estan en cache. */
    private void mostrarAdjunto(String vehiculoId) {
        AdjuntoUrlRepo.urlDeVehiculo(appContext, vehiculoId, new Callback<String>() {
            @Override
            public void onSuccess(String url) {
                if (url == null || url.isEmpty()) return;
                fotoUrl = url;
                mostrarFotoRemota(url);
            }

            @Override
            public void onError(String message) {
                // keep default placeholder
            }
        });
    }

    private void cacheFoto(Bitmap bmp) {
        if (vehiculoActual != null && vehiculoActual.id != null) {
            VehiculoAdapter.fotoCache.put(vehiculoActual.id, bmp);
        }
    }

    // Utilidades de vista -------------------------------------------------

    /**
     * Las vistas se resuelven por id y no por el binding: el layout puede usar
     * contenedores inline o &lt;include&gt; y el codigo funciona igual.
     */
    @SuppressWarnings("unchecked")
    private <T extends View> T vista(int id) {
        if (binding == null) return null;
        return (T) binding.getRoot().findViewById(id);
    }

    private void click(int id, View.OnClickListener listener) {
        View v = vista(id);
        if (v != null) v.setOnClickListener(listener);
    }

    private void setTexto(int id, String valor) {
        TextView tv = vista(id);
        if (tv != null) tv.setText(valor);
    }

    private void mostrar(int id, int visibilidad) {
        View v = vista(id);
        if (v != null) v.setVisibility(visibilidad);
    }

    private void error(int id, String mensaje) {
        TextInputLayout til = vista(id);
        if (til != null) til.setError(mensaje);
    }

    private static String texto(EditText et) {
        return et != null && et.getText() != null ? et.getText().toString().trim() : "";
    }

    private void post(Runnable r) {
        main.post(r);
    }

    private void toast(String mensaje) {
        if (!isAdded()) return;
        Toast.makeText(requireContext(), mensaje, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Foto local todavia sin subir (se eligio sin red): se reintenta.
        if (vehiculoActual != null && fotoLocalPath != null && fotoUrl == null) {
            subirFotoRemota(vehiculoActual.id, fotoLocalPath);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        fotoExecutor.shutdown();
    }
}
