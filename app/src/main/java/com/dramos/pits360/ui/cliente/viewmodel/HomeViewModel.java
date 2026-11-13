package com.dramos.pits360.ui.cliente.viewmodel;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.CitaRepository;
import com.dramos.pits360.data.CitaRepositoryImpl;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.data.api.TokenStore;
import com.dramos.pits360.model.Cita;
import com.dramos.pits360.model.Vehiculo;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HomeViewModel {

    public static class HomeData {
        public Vehiculo vehiculo;
        public int vehiculosCount;
        public int citasActivas;
        public Cita proximaCita;
        public String tallerNombre;
        public String tallerDireccion;
        public String servicioNombre;
        public boolean online;
        public long lastSyncAt;
    }

    private final CitaRepository citaRepository;
    private final VehiculoRepository vehiculoRepository;
    private final TokenStore tokenStore;
    private final ConnectivityManager connectivityManager;

    public HomeViewModel(Context context) {
        Context app = context.getApplicationContext();
        this.citaRepository = new CitaRepositoryImpl(app);
        this.vehiculoRepository = new VehiculoRepositoryImpl(app);
        this.tokenStore = new TokenStore(app);
        this.connectivityManager = (ConnectivityManager)
                app.getSystemService(Context.CONNECTIVITY_SERVICE);
    }

    public void loadHomeData(Callback<HomeData> callback) {
        vehiculoRepository.getVehiculos(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> vehiculos) {
                cargarCitas(base(vehiculos), callback);
            }

            @Override
            public void onError(String message) {
                cargarCitas(base(null), callback);
            }
        });
    }

    private HomeData base(List<Vehiculo> vehiculos) {
        HomeData data = new HomeData();
        data.vehiculosCount = vehiculos != null ? vehiculos.size() : 0;
        data.vehiculo = data.vehiculosCount > 0 ? vehiculos.get(0) : null;
        data.online = isOnline();
        data.lastSyncAt = tokenStore.getLastSyncAt();
        return data;
    }

    /** Snapshot de Room (vehiculos + citas): pintado inmediato, sin red. */
    public void loadHomeDataDeCache(Callback<HomeData> callback) {
        vehiculoRepository.getVehiculosDeCache(new Callback<List<Vehiculo>>() {
            @Override
            public void onSuccess(List<Vehiculo> vehiculos) {
                HomeData data = base(vehiculos);
                citaRepository.getCitasDeCache(new Callback<List<Cita>>() {
                    @Override
                    public void onSuccess(List<Cita> citas) {
                        completar(data, citas);
                        callback.onSuccess(data);
                    }

                    @Override
                    public void onError(String message) {
                        callback.onSuccess(data);
                    }
                });
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private void cargarCitas(HomeData data, Callback<HomeData> callback) {
        citaRepository.getCitas(new Callback<List<Cita>>() {
            @Override
            public void onSuccess(List<Cita> citas) {
                completar(data, citas);
                callback.onSuccess(data);
            }

            @Override
            public void onError(String message) {
                // Sin citas no rompe el home: el vehiculo y el estado de sync ya cargaron.
                callback.onSuccess(data);
            }
        });
    }

    private static void completar(HomeData data, List<Cita> citas) {
        String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        Cita proxima = null;
        int activas = 0;
        for (Cita cita : citas) {
            String estado = cita.estado != null ? cita.estado : "";
            boolean activa = "PROGRAMADA".equals(estado) || "CONFIRMADA".equals(estado);
            if (!activa) continue;
            if (cita.fecha == null || cita.fecha.compareTo(hoy) < 0) continue;
            activas++;
            if (proxima == null || clave(cita).compareTo(clave(proxima)) < 0) {
                proxima = cita;
            }
        }
        data.citasActivas = activas;
        data.proximaCita = proxima;
        if (proxima != null) {
            data.tallerNombre = proxima.taller != null ? proxima.taller.nombre : null;
            data.tallerDireccion = proxima.taller != null ? proxima.taller.direccion : null;
            data.servicioNombre = proxima.servicio != null
                    ? proxima.servicio : proxima.servicioId;
        }
    }

    private static String clave(Cita cita) {
        return (cita.fecha != null ? cita.fecha : "") + " " + (cita.hora != null ? cita.hora : "");
    }

    private boolean isOnline() {
        if (connectivityManager == null) return false;
        Network network = connectivityManager.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
