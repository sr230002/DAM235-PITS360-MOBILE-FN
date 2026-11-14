package com.dramos.pits360.ui.admin;

import android.app.Dialog;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;

import com.dramos.pits360.R;
import com.dramos.pits360.databinding.DialogUbicacionPickerBinding;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Selector de coordenadas del taller. Devuelve lat/lng por fragment result. */
public class UbicacionPickerFragment extends DialogFragment implements OnMapReadyCallback {

    public static final String RESULT_KEY = "ubicacion_picker";
    public static final String RESULT_LAT = "lat";
    public static final String RESULT_LNG = "lng";

    private static final String ARG_LAT = "lat";
    private static final String ARG_LNG = "lng";

    // Sin coordenadas previas: centro de San Salvador (mismo default que MapFragment).
    private static final double LAT_SV = 13.6929;
    private static final double LNG_SV = -89.2182;

    private final Handler main = new Handler(Looper.getMainLooper());
    private ExecutorService io;

    private DialogUbicacionPickerBinding binding;
    private GoogleMap map;
    private Marker marker;
    private double lat;
    private double lng;

    public static UbicacionPickerFragment nuevo(double lat, double lng) {
        UbicacionPickerFragment f = new UbicacionPickerFragment();
        Bundle args = new Bundle();
        args.putDouble(ARG_LAT, lat);
        args.putDouble(ARG_LNG, lng);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, 0);
        Bundle args = getArguments();
        lat = args != null ? args.getDouble(ARG_LAT) : LAT_SV;
        lng = args != null ? args.getDouble(ARG_LNG) : LNG_SV;
        if (!valida(lat, lng)) {
            lat = LAT_SV;
            lng = LNG_SV;
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogUbicacionPickerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnCancelar.setOnClickListener(v -> dismiss());
        binding.btnUsar.setOnClickListener(v -> devolver());
        pintarCoords();
        buscarDireccion();

        // Carga diferida como MapFragment: deja pintar la vista antes de inicializar.
        main.postDelayed(() -> {
            if (!isAdded()) return;
            Fragment f = getChildFragmentManager().findFragmentById(R.id.map_picker);
            if (f instanceof SupportMapFragment) {
                ((SupportMapFragment) f).getMapAsync(this);
            }
        }, 300);
        // Sin Play Services ni clave el mapa nunca avisa: se informa sin bloquear.
        main.postDelayed(() -> {
            if (isAdded() && binding != null && map == null) {
                binding.tvDireccion.setText(R.string.cat_mapa_no_disponible);
            }
        }, 8000);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        if (binding == null) return;
        map = googleMap;
        map.getUiSettings().setMapToolbarEnabled(false);
        marker = map.addMarker(new MarkerOptions()
                .position(new LatLng(lat, lng))
                .draggable(true));
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(lat, lng), 15f));
        map.setOnMapClickListener(p -> mover(p));
        map.setOnMarkerDragListener(new GoogleMap.OnMarkerDragListener() {
            @Override
            public void onMarkerDragStart(@NonNull Marker m) {
            }

            @Override
            public void onMarkerDrag(@NonNull Marker m) {
            }

            @Override
            public void onMarkerDragEnd(@NonNull Marker m) {
                mover(m.getPosition());
            }
        });
        binding.btnUsar.setEnabled(true);
    }

    private void mover(LatLng p) {
        lat = p.latitude;
        lng = p.longitude;
        if (marker != null) marker.setPosition(p);
        if (map != null) map.animateCamera(CameraUpdateFactory.newLatLng(p));
        pintarCoords();
        buscarDireccion();
    }

    private void pintarCoords() {
        if (binding == null) return;
        binding.tvCoords.setText(String.format(Locale.US, "%.5f, %.5f", lat, lng));
    }

    private void devolver() {
        Bundle r = new Bundle();
        r.putDouble(RESULT_LAT, lat);
        r.putDouble(RESULT_LNG, lng);
        getParentFragmentManager().setFragmentResult(RESULT_KEY, r);
        dismiss();
    }

    // Best-effort: sin red queda el texto por defecto, nunca bloquea la UI.
    private void buscarDireccion() {
        if (binding == null) return;
        if (!Geocoder.isPresent()) {
            binding.tvDireccion.setText(R.string.cat_ubicacion_sin_direccion);
            return;
        }
        binding.tvDireccion.setText(R.string.cat_ubicacion_buscando);
        if (io == null) io = Executors.newSingleThreadExecutor();
        final ExecutorService ejecutor = io;
        final Geocoder geocoder = new Geocoder(requireContext().getApplicationContext(),
                Locale.getDefault());
        final double la = lat;
        final double ln = lng;
        ejecutor.execute(() -> {
            String dir = null;
            try {
                List<Address> r = geocoder.getFromLocation(la, ln, 1);
                if (r != null && !r.isEmpty()) dir = r.get(0).getAddressLine(0);
            } catch (Exception ignored) {
                // Sin red o limite del geocoder: se queda el texto de busqueda.
            }
            final String texto = dir;
            main.post(() -> {
                if (!isAdded() || binding == null) return;
                binding.tvDireccion.setText(texto != null && !texto.trim().isEmpty()
                        ? texto : getString(R.string.cat_ubicacion_sin_direccion));
            });
        });
    }

    private static boolean valida(double la, double ln) {
        return !(la == 0 && ln == 0) && la >= 13.0 && la <= 14.5 && ln >= -90.5 && ln <= -87.5;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog d = getDialog();
        if (d == null || d.getWindow() == null) return;
        d.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT);
        d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        main.removeCallbacksAndMessages(null);
        if (io != null) io.shutdownNow();
        io = null;
        map = null;
        marker = null;
        binding = null;
    }
}
