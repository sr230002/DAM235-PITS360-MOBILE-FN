# Task F1.5 — Mock Data Layer Report

## Status: COMPLETE

## Summary

Created 19 Java files: 6 model POJOs, 7 repository interfaces (including `Callback<T>`), and 6 fake repository implementations with hardcoded data and 800ms simulated latency.

## Files Created

### Models (`app/src/main/java/com/dramos/pits360/model/`)
| File | Fields |
|------|--------|
| `User.java` | id, nombre, email, rol |
| `Vehiculo.java` | id, placa, marca, modelo, anio, kilometraje |
| `Orden.java` | id, numero, estado, vehiculo, taller, fecha, total |
| `Cita.java` | id, fecha, hora, estado, vehiculo, taller |
| `Taller.java` | id, nombre, direccion, telefono, rating |
| `Servicio.java` | id, nombre, descripcion, precio, duracion |

### Repository Interfaces (`app/src/main/java/com/dramos/pits360/data/`)
| File | Methods |
|------|---------|
| `Callback.java` | `onSuccess(T)`, `onError(String)` |
| `AuthRepository.java` | `login`, `register` |
| `VehiculoRepository.java` | `getVehiculos`, `getVehiculo` |
| `OrdenRepository.java` | `getOrdenes`, `getOrden` |
| `CitaRepository.java` | `getCitas` |
| `TallerRepository.java` | `getTalleres` |
| `ServicioRepository.java` | `getServicios` |

### Fake Implementations (`app/src/main/java/com/dramos/pits360/data/fake/`)
| File | Items |
|------|-------|
| `FakeAuthRepository.java` | Returns mock User on login/register |
| `FakeVehiculoRepository.java` | 3 vehicles (Toyota, Honda, Chevrolet) |
| `FakeOrdenRepository.java` | 3 orders with different statuses |
| `FakeCitaRepository.java` | 3 appointments |
| `FakeTallerRepository.java` | 3 workshops with ratings |
| `FakeServicioRepository.java` | 3 services (oil change, alignment, balancing) |

## Design Decisions

- **POJOs with public fields** — simplest approach, no boilerplate getters/setters needed for mock layer
- **800ms delay** via `Handler(Looper.getMainLooper()).postDelayed()` — simulates network latency on main thread
- **Defensive copies** — `getVehiculos`/`getOrdenes`/`getCitas`/`getTalleres`/`getServicios` return `new ArrayList<>(...)` to prevent external mutation of internal state
- **Error handling** — `getVehiculo` and `getOrden` call `callback.onError()` when id not found
- **No external dependencies** — pure Java + Android `Handler`/`Looper`

## Verification

- All interfaces match brief signatures exactly
- All fakes use `Handler(Looper.getMainLooper()).postDelayed(..., 800)` pattern
- No edits to `DAM235-PITS360` sibling project
- No LiveData used (callbacks only, per constraints)
