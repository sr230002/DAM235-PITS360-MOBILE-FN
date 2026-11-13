package com.dramos.pits360.ui.cliente;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.dramos.pits360.R;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.ui.Pits360Ui;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    // Punto por defecto: San Salvador (centro ciudad).
    private static final double LAT_SV = 13.6929;
    private static final double LNG_SV = -89.2182;

    private final Executor io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private GoogleMap map;
    private String tallerId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tallerId = getArguments() != null ? getArguments().getString("tallerId") : null;

        Toolbar toolbar = view.findViewById(R.id.top_app_bar);
        Pits360Ui.setupTopBar(toolbar, view);
        if (tallerId != null) {
            // Llegado desde el detalle de taller: la flecha vuelve atras.
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            toolbar.setNavigationOnClickListener(v ->
                    Navigation.findNavController(v).popBackStack());
        }

        // Verifica Google Play Services antes de cargar el mapa: si no esta
        // disponible, no se queda congelado intentando inicializarlo.
        com.google.android.gms.common.GoogleApiAvailability api =
                com.google.android.gms.common.GoogleApiAvailability.getInstance();
        int code = api.isGooglePlayServicesAvailable(requireContext());
        if (code != com.google.android.gms.common.ConnectionResult.SUCCESS) {
            if (api.isUserResolvableError(code)) {
                api.getErrorDialog(requireActivity(), code, 9001);
            } else {
                android.widget.Toast.makeText(requireContext(),
                        "Google Play Services no disponible", android.widget.Toast.LENGTH_LONG).show();
            }
            return;
        }
        // Carga diferida: deja que la vista se pinte primero (evita bloquear el
        // hilo principal y el crash de JavaCronetEngine).
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isAdded()) return;
            Fragment mf = getChildFragmentManager().findFragmentById(R.id.map);
            if (mf instanceof SupportMapFragment) {
                ((SupportMapFragment) mf).getMapAsync(this);
            }
        }, 300);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        if (isAdded()) {
            loadTalleres();
        }
    }

    // Room no admite main thread: lee en background, pinta en main.
    private void loadTalleres() {
        Context app = requireContext().getApplicationContext();
        io.execute(() -> {
            List<TallerEntity> talleres;
            try {
                AppDatabase db = AppDatabase.getInstance(app);
                talleres = db.tallerDao().getAll();
            } catch (Exception e) {
                talleres = Collections.emptyList();
            }
            final List<TallerEntity> result = talleres;
            main.post(() -> {
                if (!isAdded() || map == null) return;
                paint(result);
            });
        });
    }

    private void paint(List<TallerEntity> talleres) {
        map.clear();
        // Si se abrio desde el detalle de un taller, se muestra SOLO ese.
        List<TallerEntity> aMostrar = talleres;
        if (tallerId != null) {
            List<TallerEntity> filtrados = new ArrayList<>();
            for (TallerEntity t : talleres) {
                if (tallerId.equals(t.id)) filtrados.add(t);
            }
            if (!filtrados.isEmpty()) aMostrar = filtrados;
        }
        int pintados = 0;
        for (TallerEntity t : aMostrar) {
            // Sin coordenadas el marcador caeria en 0,0 (golfo de Guinea).
            if (t.latitud == 0 && t.longitud == 0) {
                continue;
            }
            map.addMarker(new MarkerOptions()
                    .position(new LatLng(t.latitud, t.longitud))
                    .title(t.nombre)
                    .snippet(t.direccion));
            pintados++;
        }
        if (pintados == 0) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(LAT_SV, LNG_SV), 12));
            return;
        }
        TallerEntity target = tallerId != null ? findById(talleres, tallerId) : null;
        float zoom;
        if (target != null) {
            zoom = 16f;
        } else {
            target = talleres.get(0);
            zoom = 13f;
        }
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(
                new LatLng(target.latitud, target.longitud), zoom));
    }

    private static TallerEntity findById(List<TallerEntity> talleres, String id) {
        for (TallerEntity t : talleres) {
            if (t.id != null && t.id.equals(id)) {
                return t;
            }
        }
        return null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        map = null;
    }
}
