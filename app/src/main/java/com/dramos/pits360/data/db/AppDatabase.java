package com.dramos.pits360.data.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.dramos.pits360.data.dao.CitaDao;
import com.dramos.pits360.data.dao.HorarioDao;
import com.dramos.pits360.data.dao.OrdenDao;
import com.dramos.pits360.data.dao.OrdenEventoDao;
import com.dramos.pits360.data.dao.PagoDao;
import com.dramos.pits360.data.dao.ServicioDao;
import com.dramos.pits360.data.dao.TallerDao;
import com.dramos.pits360.data.dao.TecnicoDao;
import com.dramos.pits360.data.dao.UsuarioDao;
import com.dramos.pits360.data.dao.VehiculoDao;
import com.dramos.pits360.data.entity.CitaEntity;
import com.dramos.pits360.data.entity.HorarioEntity;
import com.dramos.pits360.data.entity.OrdenEntity;
import com.dramos.pits360.data.entity.OrdenEventoEntity;
import com.dramos.pits360.data.entity.PagoEntity;
import com.dramos.pits360.data.entity.ServicioEntity;
import com.dramos.pits360.data.entity.TallerEntity;
import com.dramos.pits360.data.entity.TecnicoEntity;
import com.dramos.pits360.data.entity.UserEntity;
import com.dramos.pits360.data.entity.VehiculoEntity;

@Database(
        entities = {
                VehiculoEntity.class,
                OrdenEntity.class,
                CitaEntity.class,
                TallerEntity.class,
                ServicioEntity.class,
                UserEntity.class,
                HorarioEntity.class,
                PagoEntity.class,
                OrdenEventoEntity.class,
                TecnicoEntity.class
        },
        version = AppDatabase.VERSION,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public static final int VERSION = 13;

    private static volatile AppDatabase instance;

    public abstract VehiculoDao vehiculoDao();

    public abstract OrdenDao ordenDao();

    public abstract CitaDao citaDao();

    public abstract TallerDao tallerDao();

    public abstract ServicioDao servicioDao();

    public abstract UsuarioDao usuarioDao();

    public abstract HorarioDao horarioDao();

    public abstract PagoDao pagoDao();

    public abstract OrdenEventoDao ordenEventoDao();

    public abstract TecnicoDao tecnicoDao();

    public static final Migration MIGRATION_7_8 = new Migration(7, 8) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE citas ADD COLUMN usuario_id TEXT");
            db.execSQL("ALTER TABLE citas ADD COLUMN servicio_id TEXT");
            db.execSQL("ALTER TABLE ordenes ADD COLUMN usuario_id TEXT");
            db.execSQL("ALTER TABLE ordenes ADD COLUMN servicio_id TEXT");
            db.execSQL("ALTER TABLE servicios ADD COLUMN taller_id TEXT");
            db.execSQL("ALTER TABLE servicios ADD COLUMN foto_url TEXT");
            db.execSQL("ALTER TABLE servicios ADD COLUMN activo INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE talleres ADD COLUMN foto_url TEXT");
            db.execSQL("ALTER TABLE talleres ADD COLUMN descripcion TEXT");
            db.execSQL("ALTER TABLE talleres ADD COLUMN activo INTEGER NOT NULL DEFAULT 1");
            db.execSQL("CREATE TABLE IF NOT EXISTS horarios (id TEXT PRIMARY KEY NOT NULL, taller_id TEXT NOT NULL, dia_semana INTEGER NOT NULL, hora_inicio TEXT NOT NULL, hora_fin TEXT NOT NULL, activo INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS pagos (id TEXT PRIMARY KEY NOT NULL, orden_id TEXT NOT NULL, monto REAL NOT NULL, metodo TEXT NOT NULL, estado TEXT NOT NULL, referencia TEXT, fecha_pago TEXT NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS orden_eventos (id TEXT PRIMARY KEY NOT NULL, orden_id TEXT NOT NULL, estado TEXT NOT NULL, nota TEXT, usuario_id TEXT, fecha TEXT NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS tecnicos (id TEXT PRIMARY KEY NOT NULL, nombre TEXT NOT NULL, email TEXT NOT NULL, telefono TEXT, taller_id TEXT)");
        }
    };

    /** El dueño de cada vehiculo: sin el, la cache offline mezcla vehiculos de usuarios. */
    public static final Migration MIGRATION_8_9 = new Migration(8, 9) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE vehiculos ADD COLUMN usuario_id TEXT");
        }
    };

    /** Ciudad del taller y categoria del servicio: alimentan los filtros del directorio. */
    public static final Migration MIGRATION_9_10 = new Migration(9, 10) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE talleres ADD COLUMN ciudad TEXT");
            db.execSQL("ALTER TABLE servicios ADD COLUMN categoria TEXT");
        }
    };

    /** Combustible y VIN: datos opcionales de la ficha (null en filas viejas). */
    public static final Migration MIGRATION_10_11 = new Migration(10, 11) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE vehiculos ADD COLUMN combustible TEXT");
            db.execSQL("ALTER TABLE vehiculos ADD COLUMN vin TEXT");
        }
    };

    /** Estado e id de la OT que devuelve la API en cada cita convertida. */
    public static final Migration MIGRATION_11_12 = new Migration(11, 12) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE citas ADD COLUMN estado_orden TEXT");
            db.execSQL("ALTER TABLE citas ADD COLUMN orden_id TEXT");
        }
    };

    /** Foto del cliente en la cita: null en filas viejas (avatar con iniciales). */
    public static final Migration MIGRATION_12_13 = new Migration(12, 13) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE citas ADD COLUMN cliente_foto_url TEXT");
        }
    };

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "pits360.db"
                            )
                            .addMigrations(MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
                                    MIGRATION_11_12, MIGRATION_12_13)
                            .build();
                }
            }
        }
        return instance;
    }
}
