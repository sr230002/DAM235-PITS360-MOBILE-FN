package com.dramos.pits360.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;

import com.dramos.pits360.data.db.AppDatabase;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class RoomMigrationTest {

    private static final String DB_NAME = "migracion-7-12.db";

    private Context context;
    private AppDatabase db;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        context.deleteDatabase(DB_NAME);
        crearEsquemaV7();
    }

    @After
    public void tearDown() {
        if (db != null) {
            db.close();
        }
        context.deleteDatabase(DB_NAME);
    }

    @Test
    public void migracion_7_12_conservaDatosYAgregaEsquemaNuevo() {
        assertEquals(13, AppDatabase.VERSION);

        db = Room.databaseBuilder(context, AppDatabase.class, DB_NAME)
                .addMigrations(AppDatabase.MIGRATION_7_8, AppDatabase.MIGRATION_8_9,
                        AppDatabase.MIGRATION_9_10, AppDatabase.MIGRATION_10_11,
                        AppDatabase.MIGRATION_11_12, AppDatabase.MIGRATION_12_13)
                .allowMainThreadQueries()
                .build();

        VehiculoEntity vehiculo = db.vehiculoDao().getById("veh-1");
        assertNotNull("El vehiculo legacy se perdio en la migracion", vehiculo);
        assertEquals("P123-456", vehiculo.placa);
        assertEquals(15000, vehiculo.kilometraje);
        assertNull("Una fila vieja no tiene combustible", vehiculo.combustible);

        OrdenEntity orden = db.ordenDao().getById("ord-1");
        assertNotNull("La orden legacy se perdio en la migracion", orden);

        assertTrue(columnas("servicios").containsAll(
                Arrays.asList("taller_id", "foto_url", "activo", "categoria")));
        assertTrue(columnas("talleres").containsAll(
                Arrays.asList("foto_url", "descripcion", "activo", "ciudad")));
        assertTrue(columnas("citas").containsAll(
                Arrays.asList("usuario_id", "servicio_id", "estado_orden", "orden_id",
                        "cliente_foto_url")));
        assertTrue(columnas("ordenes").containsAll(
                Arrays.asList("usuario_id", "servicio_id")));
        assertTrue(columnas("vehiculos").contains("usuario_id"));
        assertTrue(columnas("vehiculos").contains("combustible"));
        assertTrue(columnas("vehiculos").contains("vin"));

        assertTrue(tablaExiste("horarios"));
        assertTrue(tablaExiste("pagos"));
        assertTrue(tablaExiste("orden_eventos"));
        assertTrue(tablaExiste("tecnicos"));
    }

    private void crearEsquemaV7() {
        File file = context.getDatabasePath(DB_NAME);
        File dir = file.getParentFile();
        if (dir != null) {
            dir.mkdirs();
        }
        SQLiteDatabase legacy = SQLiteDatabase.openOrCreateDatabase(file, null);
        try {
            legacy.execSQL("CREATE TABLE vehiculos (id TEXT NOT NULL PRIMARY KEY, placa TEXT, marca TEXT, "
                    + "modelo TEXT, anio INTEGER NOT NULL, kilometraje INTEGER NOT NULL, "
                    + "estado_sincronizacion TEXT NOT NULL, actualizado_en INTEGER NOT NULL, "
                    + "foto_url TEXT, foto_local_path TEXT)");
            legacy.execSQL("CREATE TABLE citas (id TEXT NOT NULL PRIMARY KEY, fecha TEXT, hora TEXT, "
                    + "estado TEXT, vehiculoId TEXT, tallerId TEXT)");
            legacy.execSQL("CREATE TABLE ordenes (id TEXT NOT NULL PRIMARY KEY, numero TEXT, estado TEXT, "
                    + "vehiculoId TEXT, tallerId TEXT, fecha TEXT, total REAL NOT NULL, tecnicoId TEXT, "
                    + "citaId TEXT, nota TEXT, trabajos TEXT, metodoPago TEXT, avance INTEGER)");
            legacy.execSQL("CREATE TABLE talleres (id TEXT NOT NULL PRIMARY KEY, nombre TEXT, direccion TEXT, "
                    + "telefono TEXT, rating REAL NOT NULL, latitud REAL NOT NULL, longitud REAL NOT NULL)");
            legacy.execSQL("CREATE TABLE servicios (id TEXT NOT NULL PRIMARY KEY, nombre TEXT, descripcion TEXT, "
                    + "precio REAL NOT NULL, duracion INTEGER NOT NULL)");
            legacy.execSQL("CREATE TABLE usuarios (email TEXT NOT NULL PRIMARY KEY, nombre_completo TEXT NOT NULL, "
                    + "password TEXT NOT NULL, rol TEXT NOT NULL, pendiente_sincronizacion INTEGER NOT NULL, "
                    + "telefono TEXT, ciudad TEXT, foto_url TEXT)");

            legacy.execSQL("INSERT INTO vehiculos (id, placa, marca, modelo, anio, kilometraje, "
                    + "estado_sincronizacion, actualizado_en) "
                    + "VALUES ('veh-1', 'P123-456', 'Toyota', 'Corolla', 2020, 15000, 'SYNCED', 1700000000000)");
            legacy.execSQL("INSERT INTO ordenes (id, numero, estado, vehiculoId, tallerId, fecha, total) "
                    + "VALUES ('ord-1', 'ORD-1', 'ABIERTA', 'veh-1', 'tall-1', '2026-01-10', 250.0)");
            legacy.execSQL("PRAGMA user_version = 7");
        } finally {
            legacy.close();
        }
    }

    private Set<String> columnas(String tabla) {
        Set<String> nombres = new HashSet<>();
        try (Cursor cursor = db.getOpenHelper().getReadableDatabase()
                .query("PRAGMA table_info(" + tabla + ")")) {
            int idx = cursor.getColumnIndexOrThrow("name");
            while (cursor.moveToNext()) {
                nombres.add(cursor.getString(idx));
            }
        }
        return nombres;
    }

    private boolean tablaExiste(String tabla) {
        try (Cursor cursor = db.getOpenHelper().getReadableDatabase().query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", new Object[]{tabla})) {
            return cursor.moveToFirst();
        }
    }
}
