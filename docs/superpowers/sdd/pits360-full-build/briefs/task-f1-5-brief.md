# Task F1.5 — Mock data layer

## Qué es esto

Ola 2 de Pits360. Crear interfaces Repository + implementaciones fake con datos hardcodeados.

## Requisitos exactos

### Package `com.dramos.pits360.data`

Crear interfaces:

```java
public interface AuthRepository {
    void login(String email, String password, Callback<User> callback);
    void register(User user, Callback<User> callback);
}

public interface VehiculoRepository {
    void getVehiculos(Callback<List<Vehiculo>> callback);
    void getVehiculo(String id, Callback<Vehiculo> callback);
}

public interface OrdenRepository {
    void getOrdenes(Callback<List<Orden>> callback);
    void getOrden(String id, Callback<Orden> callback);
}

public interface CitaRepository {
    void getCitas(Callback<List<Cita>> callback);
}

public interface TallerRepository {
    void getTalleres(Callback<List<Taller>> callback);
}

public interface ServicioRepository {
    void getServicios(Callback<List<Servicio>> callback);
}

public interface Callback<T> {
    void onSuccess(T result);
    void onError(String message);
}
```

### Implementaciones fake

`FakeAuthRepository`, `FakeVehiculoRepository`, `FakeOrdenRepository`, `FakeCitaRepository`, `FakeTallerRepository`, `FakeServicioRepository`.

Cada una con `Handler(Looper.getMainLooper()).postDelayed(() -> callback.onSuccess(datos), 800)`.

### Modelos

Crear clases modelo en `com.dramos.pits360.model`:
- `User` (id, nombre, email, rol)
- `Vehiculo` (id, placa, marca, modelo, anio, kilometraje)
- `Orden` (id, numero, estado, vehiculo, taller, fecha, total)
- `Cita` (id, fecha, hora, estado, vehiculo, taller)
- `Taller` (id, nombre, direccion, telefono, rating)
- `Servicio` (id, nombre, descripcion, precio, duracion)

## Restricciones

- No editar `DAM235-PITS360`
- No usar LiveData (solo callbacks por ahora)
- Datos hardcodeados en cada FakeRepository

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-5-report.md`.
