# Task F1.6 — DAO stubs

## Qué es esto

Ola 2 de Pits360. Crear contratos DAO preparados para Room (F6.1).

## Requisitos exactos

### Package `com.dramos.pits360.data.dao`

Crear interfaces stub (sin anotaciones Room aún — solo contratos):

```java
public interface VehiculoDao {
    List<Vehiculo> getAll();
    Vehiculo getById(String id);
    void insert(Vehiculo vehiculo);
    void update(Vehiculo vehiculo);
    void delete(String id);
}

public interface OrdenDao {
    List<Orden> getAll();
    Orden getById(String id);
    void insert(Orden orden);
}

public interface CitaDao {
    List<Cita> getAll();
    Cita getById(String id);
}

public interface TallerDao {
    List<Taller> getAll();
    Taller getById(String id);
}

public interface ServicioDao {
    List<Servicio> getAll();
}
```

### Package `com.dramos.pits360.data.db`

Crear clase `AppDatabase` stub:

```java
public class AppDatabase {
    private static AppDatabase instance;
    
    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabase();
        }
        return instance;
    }
    
    public VehiculoDao vehiculoDao() { return null; }
    public OrdenDao ordenDao() { return null; }
    public CitaDao citaDao() { return null; }
    public TallerDao tallerDao() { return null; }
    public ServicioDao servicioDao() { return null; }
}
```

## Restricciones

- No editar `DAM235-PITS360`
- No dependencias Room aún (solo contratos)
- Preparado para F6.1

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-6-report.md`.
