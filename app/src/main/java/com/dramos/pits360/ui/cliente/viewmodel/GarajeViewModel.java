package com.dramos.pits360.ui.cliente.viewmodel;

import com.dramos.pits360.data.Callback;
import com.dramos.pits360.data.VehiculoRepository;
import com.dramos.pits360.data.VehiculoRepositoryImpl;
import com.dramos.pits360.model.Vehiculo;
import java.util.List;

public class GarajeViewModel {

    private final VehiculoRepository vehiculoRepository;

    public GarajeViewModel(android.content.Context context) {
        this.vehiculoRepository = new VehiculoRepositoryImpl(context.getApplicationContext());
    }

    public void loadVehiculos(Callback<List<Vehiculo>> callback) {
        vehiculoRepository.getVehiculos(callback);
    }

    /** Room primero: la lista aparece sin esperar red. */
    public void loadVehiculosDeCache(Callback<List<Vehiculo>> callback) {
        vehiculoRepository.getVehiculosDeCache(callback);
    }
}
