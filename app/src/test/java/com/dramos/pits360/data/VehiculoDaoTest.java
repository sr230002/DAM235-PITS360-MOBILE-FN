package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import androidx.room.Room;

import com.dramos.pits360.data.dao.VehiculoDao;
import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.VehiculoEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class VehiculoDaoTest {

    private AppDatabase db;
    private VehiculoDao dao;

    @Before
    public void setUp() {
        Context context = RuntimeEnvironment.getApplication();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        dao = db.vehiculoDao();
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void getAll_excluyeVehiculosPendientesDeBorrado() {
        dao.insert(vehiculo("v1", VehiculoEntity.SYNCED));
        dao.insert(vehiculo("v2", VehiculoEntity.PENDING_CREATE));
        dao.insert(vehiculo("v3", VehiculoEntity.PENDING_DELETE));

        List<VehiculoEntity> result = dao.getAll();

        assertEquals(2, result.size());
    }

    @Test
    public void countPendientes_cuentaTodosLosDistintosDeSynced() {
        dao.insert(vehiculo("v1", VehiculoEntity.SYNCED));
        dao.insert(vehiculo("v2", VehiculoEntity.PENDING_CREATE));
        dao.insert(vehiculo("v3", VehiculoEntity.PENDING_DELETE));

        assertEquals(2, dao.countPendientes());
    }

    @Test
    public void getPendientes_devuelveLosNoSincronizados() {
        dao.insert(vehiculo("v1", VehiculoEntity.SYNCED));
        dao.insert(vehiculo("v2", VehiculoEntity.PENDING_CREATE));
        dao.insert(vehiculo("v3", VehiculoEntity.PENDING_DELETE));

        List<VehiculoEntity> pendientes = dao.getPendientes();

        assertEquals(2, pendientes.size());
    }

    @Test
    public void insert_persisteLasColumnasDeFoto() {
        VehiculoEntity v = vehiculo("v1", VehiculoEntity.SYNCED);
        v.fotoUrl = "https://api.pits360.local/fotos/v1.jpg";
        v.fotoLocalPath = "/data/user/0/com.dramos.pits360/files/v1.jpg";

        dao.insert(v);

        VehiculoEntity guardada = dao.getById("v1");
        assertEquals("https://api.pits360.local/fotos/v1.jpg", guardada.fotoUrl);
        assertEquals("/data/user/0/com.dramos.pits360/files/v1.jpg", guardada.fotoLocalPath);
    }

    @Test
    public void insert_persisteCombustibleYVin() {
        VehiculoEntity v = vehiculo("v1", VehiculoEntity.SYNCED);
        v.combustible = "DIESEL";
        v.vin = "8AJHA8CD3N0191234";

        dao.insert(v);

        VehiculoEntity guardada = dao.getById("v1");
        assertEquals("DIESEL", guardada.combustible);
        assertEquals("8AJHA8CD3N0191234", guardada.vin);
    }

    private static VehiculoEntity vehiculo(String id, String estado) {
        VehiculoEntity v = new VehiculoEntity();
        v.id = id;
        v.placa = "ABC" + id;
        v.marca = "Toyota";
        v.modelo = "Corolla";
        v.anio = 2020;
        v.kilometraje = 1000;
        v.estadoSincronizacion = estado;
        return v;
    }
}
