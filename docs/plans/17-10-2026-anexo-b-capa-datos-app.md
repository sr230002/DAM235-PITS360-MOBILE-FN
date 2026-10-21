# ANEXO B — Capa de datos real de la app (cierre Pits360)

- **Fecha:** 17-10-2026 · **Ítem:** 1.2 del `17-10-2026-plan-cierre-proyecto-pits360.md`
- **Alcance:** diseño; ninguna línea de código implementada por este anexo.
- **Base verificada:** `VehiculoRepositoryImpl` (patrón copiar pegar), `SyncRepository` (pull 5 tablas), `AppDatabase` v1, 5 DAOs con `getAll/getById/insertAll/observeAll`, `Pits360Api` (12 llamadas), `Callback<T>`, `ApiResponse{data,message,method}`, specs `16-10-2026-spec-pits360-api.md` (ADR-10: JSON plano idéntico a las entidades Room) y plan de cierre (ítem 1.1, anexo A del contrato de endpoints nuevos).
- **Regla global:** todo `*Impl` nuevo copia la estructura de `data/VehiculoRepositoryImpl.java` (constructor `RetrofitClient.getInstance(context)` + `AppDatabase.getInstance(context)` + `ioExecutor` single-thread; envelope check → cache → `callback.onSuccess(mapAll(...))`; `onFailure` → `loadFromCache`). No Hilt, no corrutinas, no capas nuevas.

---

## 1. Repositorios a crear

| Repositorio (interfaz ya existe) | Clase nueva | Métodos (firma exacta) | Endpoint que usa | Tabla Room | Archivo a crear (raíz `app/src/main/java/com/dramos/pits360/`) |
|---|---|---|---|---|---|
| `data/OrdenRepository` | `OrdenRepositoryImpl` | `getOrdenes(Callback<List<Orden>>)` · `getOrden(String id, Callback<Orden>)` | `GET /api/ordenes` (getOrden **no** llama a la API: cache Room `ordenDao().getById(id)`) | `ordenes` | `data/OrdenRepositoryImpl.java` |
| `data/CitaRepository` | `CitaRepositoryImpl` | `getCitas(Callback<List<Cita>>)` · `crear(Cita, Callback<Cita>)` *(método nuevo en la interfaz, ver §3)* | `GET /api/citas` · `POST /api/citas` | `citas` | `data/CitaRepositoryImpl.java` |
| `data/TallerRepository` | `TallerRepositoryImpl` | `getTalleres(Callback<List<Taller>>)` | `GET /api/talleres` | `talleres` | `data/TallerRepositoryImpl.java` |
| `data/ServicioRepository` | `ServicioRepositoryImpl` | `getServicios(Callback<List<Servicio>>)` | `GET /api/servicios` | `servicios` | `data/ServicioRepositoryImpl.java` |

Notas de diseño (copiar de `VehiculoRepositoryImpl`, no reinventar):

- `getOrdenes/getCitas/getTalleres/getServicios`: exactamente `getVehiculos` con su entidad: envelope OK → `insertAll` cache → return lista mapeada; fallo HTTP o envelope nulo → `loadFromCache`; `onFailure` → `loadFromCache` con `Throwable`.
- `OrdenRepositoryImpl.getOrden(id)`: `ioExecutor` → `ordenDao().getById(id)`; si nulo → `onError("Orden no encontrada: " + id)` (ya existe pantalla con ese fallback: `TecnicoDetalleOtFragment:80`). Envuelve el `Vehiculo`/`Taller` anidado en el `map()` (§3).
- `CitaRepository.crear`: clone de `VehiculoRepositoryImpl.crear` (`new CitaEntity(null, …)` los ids los genera el backend, Gson omite nulls) contra `POST /api/citas`; onSuccess → `insert` cache del entity retornado → `onSuccess(map(e))`; envelope con `message` → `onError(message)`; resto → `onError("Error creando cita: " + code)`; `onFailure` → `onError("Error de red: " + t.getMessage())`.

## 2. Cambios por archivo (capa datos)

| Archivo (raíz `…/com/dramos/pits360/`) | Cambio (1 línea) |
|---|---|
| `data/api/Pits360Api.java` | Añadir 2 llamadas: `@POST("citas") Call<ApiResponse<CitaEntity>> crearCita(@Body CitaEntity)` y (según anexo A) `@GET("auth/me") Call<ApiResponse<LoginResponse>>`. Único punto de conflicto entre coders → un solo coder lo edita en el lote B. |
| `data/CitaRepository.java` | Añadir método `void crear(Cita cita, Callback<Cita> callback);` (los pasos de reserva lo necesitan; hoy solo hay `getCitas`). |
| `data/dao/OrdenDao.java` | Sin cambios. |
| `data/dao/CitaDao.java` | Sin cambios. |
| `data/dao/TallerDao.java` | Sin cambios. |
| `data/dao/ServicioDao.java` | Sin cambios. |
| `data/dao/VehiculoDao.java` | Sin cambios. |
| `data/db/AppDatabase.java` | Subir `version = 1` → `2` **solo si** el anexo A añade campos a `OrdenEntity` (`tecnicoId`, `nota`); `fallbackToDestructiveMigration()` ya cubre la migración destructiva (aceptado en ADR-3 del back). |
| `data/entity/OrdenEntity.java` | Condicionado a anexo A: añadir `public String tecnicoId; public String nota;` (+ constructor). Si anexo A no cierra, dejar como está y las pantallas admin quedan solo lectura. |
| `data/sync/SyncRepository.java` | En `syncAll()`: `if (new TokenStore(context).getToken() == null) { status.setState(SyncStatus.State.SYNCED); return; }` (no sincronizar tras logout, ítem 3.5). El pull de 5 tablas ya existe y no se toca. |
| `data/AuthRepositoryImpl.java` | Tras login/register OK: persistir `LoginResponse` completo en `TokenStore` (nuevas claves `user_id`, `user_nombre`, `user_email`, `user_rol`; hoy solo guarda token) — perfil de cliente/técnico sin endpoint nuevo. |
| `data/api/TokenStore.java` | Getters/setters genéricos `save/get` para esas claves (o 4 pares específicos; ≤ 20 líneas). |
| `data/fake/*` | **No borrar** durante el lote 3; se elimina el `import`+`new Fake…` pantalla a pantalla (lote 4); borrado final de `data/fake/` cuando las 17 no las usen. |

## 3. Mapeo API ⇄ Room por entidad

ADR-10 del backend: JSON plano idéntico byte a byte a la entidad → **Gson directo cero mapeo** en los 4 `*Impl` nuevos. Los diffs están solo en la caja del modelo dominio (anidado), resueltos en el `map()` del Impl con lookups Room ya cacheados:

| Entidad | API (JSON del back) | Room | Dominio (`model.*`) · ayuda del Impl |
|---|---|---|---|
| `Vehiculo` | `{id,placa,marca,modelo,anio,kilometraje}` | `VehiculoEntity` (igual) | ya conectado; sin cambios |
| `Orden` | `{id,numero,estado,vehiculoId,tallerId,fecha,total}` | `OrdenEntity` (igual) | `Orden.vehiculo` = `vehiculoDao().getById(vehiculoId)`; `Orden.taller` = `tallerDao().getById(tallerId)`; ambos pueden ser `null` → la pantalla muestra "—" |
| `Cita` | `{id,fecha,hora,estado,vehiculoId,tallerId}` | `CitaEntity` (igual) | `Cita.vehiculo` = `vehiculoDao().getById(vehiculoId)`; `Cita.taller` = `tallerDao().getById(tallerId)`; `Cita.cliente/servicio/bahia` **no backend → derivados/placeholder (§6)** |
| `Taller` | `{id,nombre,direccion,telefono,rating}` | `TallerEntity` (igual) | sin ayuda |
| `Servicio` | `{id,nombre,descripcion,precio,duracion}` | `ServicioEntity` (igual) | sin ayuda |
| `AdjuntoDto` | multipart / `GET adjuntos/…` | sin cache Room (el backend es fuente) | `AdjuntoRepositoryImpl` ya real y conectado en `AnadirVehiculoFragment` |

`DateTime`: `fecha`/`hora` son `String` a ambos lados (ADR-9); sin parseo.

## 4. Errores y estados de UI (reutilizando `Callback<T>`)

Reparto de responsabilidades igual que hoy: el Impl devuelve `onSuccess`/`onError`; las pantallas deciden presentación. Cuatro estados, sin librerías:

1. **loading** — pantalla muestra skeleton/ProgressBar/spinner que ya use el diseño del mismo fragment; se esconde en el primer `onSuccess/onError`.
2. **empty** — `onSuccess` con lista vacía → estado "sin datos" local del fragment (texto tipo `R.string.*` existente + ilustración si ya hay).
3. **error** — `onError(message)` → `Snackbar`/`Toast` con ese `message` (los mensajes de los Impls siguen el formato del repo de vehículos: `envelope.message` si viene, o `"Error X: " + code`, `"Error de red: " + t.getMessage()`, `"Sin conexion y sin cache: " + t.getMessage()`).
4. **offline** — el Impl **lo resuelve solo**: cache Room servida como éxito + (opcional, para el banner) `SyncRepository.getSyncStatus()`/`isOnline()` navigator ligero en el fragment si quiere mostrar "sin conexión, datos locales". No se duplica nada en VMs.

Contrato implícito de los Impls nuevos (idéntico entre sí, por entidad):

```
onSuccess(result)            → lista lista para render
onError(msg)                 → msg ya humano: mensaje del envelope, red, o 404/409 del back
cache-first                  → en onFailure y en envelope inválido, Room acontece la fuente
```

## 5. Orden de implementación en lotes (archivos disjuntos)

Verificación previa del repo: `grep "Fake.*Repository|FakeCitaRepository" ui/**` entrega el mapa exacto de líneas a sustituir por pantalla.

### Lote B (capa compartida — 1 solo coder, archivos solapados entre coders)
1. `CitaRepository.java` (método `crear`) + `Pits360Api.java` (2 llamadas) — build verde.
2. `OrdenRepositoryImpl`, `CitaRepositoryImpl`, `TallerRepositoryImpl`, `ServicioRepositoryImpl` (4 archivos nuevos).
3. `AuthRepositoryImpl` + `TokenStore` (persistencia de perfil).
4. `SyncRepository` (guard logout) — archivo único, un solo punto de edición.
5. (Condicionado a anexo A) `OrdenEntity` + `AppDatabase.version=2` — mismo coder.
Criterio de éxito: `.\gradlew.bat test` + `assembleDebug` verdes y los 4 Impls compilan con el patrón del repo de vehículos.

### Lotes C–H (pantallas — cualquier coder por lote, archivos disjuntos entre lotes)

| Lote (rol) | Pantallas | Archivos exactos a tocar (raíz `…/pits360/ui/…`) |
|---|---|---|
| C — cliente listas | Home · Garaje · DetalleVehiculo | `cliente/viewmodel/HomeViewModel.java` (líneas 22–23 swap), `cliente/GarajeFragment.java` + `cliente/viewmodel/GarajeViewModel.java` (swap `new FakeVehiculoRepository` → `new VehiculoRepositoryImpl`), `cliente/DetalleVehiculoFragment.java` (línea 35 swap) |
| D — reserva (paso 1–3) | Reserva 1–3 · Confirmación | `cliente/viewmodel/ReservaViewModel.java` (líneas 42–43 swap) — pasos 1–3 la consumen solos; `cliente/ReservaPaso3Fragment.java` (al confirmar llama `citaRepository.crear(...)` nuevo) |
| E — talleres cliente | Directorio · DetalleTaller | `cliente/DirectorioFragment.java` (línea 39 swap), `cliente/DetalleTallerFragment.java` (recibe arg `tallerId` desde Directorio + carga Room) |
| F — órdenes cliente | MisOrdenes · DetalleOtCliente · PerfilCliente | `cliente/MisOrdenesFragment.java` (línea 51 swap), `cliente/DetalleOtClienteFragment.java` (línea 36 swap), `cliente/PerfilClienteFragment.java` (línea 37 swap + leer perfil de `TokenStore`, ya tiene import línea 16) |
| G — técnico | TecnicoOrdenes · TecnicoDetalleOt · TecnicoPerfil | `tecnico/TecnicoOrdenesFragment.java` (línea 50 swap), `tecnico/TecnicoDetalleOtFragment.java` (línea 45 swap), `tecnico/TecnicoPerfilFragment.java` (leer `TokenStore` perfil, ya tiene import línea 13) |
| H — admin | Dashboard · OrdenesAdmin · DetalleOtAdmin · Catalogo · Solicitudes · Configuracion | `admin/DashboardAdminFragment.java` (línea 39 swap), `admin/OrdenesAdminFragment.java` (líneas 45 y 94 swap), `admin/DetalleOtAdminFragment.java` (lectura real de `Orden` + §6 write pendiente), `admin/CatalogoFragment.java` (línea 50 swap), `admin/SolicitudesFragment.java` (§6), `admin/ConfiguracionFragment.java` (§6) |

Reglas por lote de pantalla:
- El swap es 2 líneas (import + `new XxxRepositoryImpl(requireContext().getApplicationContext())` — mismo estilo que `LoginFragment:34`).
- Ningún lote toca `data/**` → sin conflicto entre coders.
- Cada lote se valida con `assembleDebug` + smoke en emulador antes de pasar al siguiente.
- Los adapters (`OrdenAdapter`, `TallerAdapter`, `CitaAdminAdapter`, `ServicioCatalogoAdapter`, `TecnicoOrdenAdapter`, `VehiculoAdapter`) no se tocan: ya son agnósticos al repo (consumen `model.*`).

## 6. Pantallas cuyo backend NO existe (y cómo se resuelven)

Verificado contra `16-10-2026-spec-pits360-api.md` y `Pits360Api`. Tres categorías:

**A. Sin backend y derivable 100% local (implementar en lote H/C sin esperar a la API):**
- `MisOrdenes` (histórico por vehículo): filtrar `getOrdenes()` local con `vehiculoId` subset de `vehiculos` Room (ADR-7 del spec back). En la app demo esta deducción mostrará toda la lista (sin owner en la fila); se anota como limitación conocida, no como bug.
- `DetalleVehiculo` (histórico del vehículo): idem local — `getOrdenes()` filtrado por `vehiculoId` en Room, sin endpoint nuevo.
- `TecnicoOrdenes` (filtrado por técnico): sin rol-vínculo en backend (ADR-6 solo autenticación) → pantalla muestra `getOrdenes()` completo, igual que admin; el filtro por técnico queda pendiente (documentarlo en HUD si la guía lo exige).

**B. Sin backend, pantalla con datos demo controlados (mensaje explícito en la pantalla, no ya "hardcodeado"):**
- `Solicitudes (admin)`: mantener lista demo (`SolicitudesFragment:45`) hasta que anexo A aterrice; al conectar, mapear fila `CitaEntity` estado `PROGRAMADA` con placeholder `clienteNombre="—"`. Aprobar/Rechazar → `Snackbar "Próximamente"` en esta entrega salvo que ítem 2.2 (backend) se cierre primero.
- `DetalleOtAdmin` (write: cobro, pausar/avanzar, asignar técnico, editar notas): las **lecturas** pasan a real con `getOrden(id)`; los **writes** quedan como `Snackbar "Próximamente"` con String fijo (pendiente ítems 2.2/2.3). No borrar la lógica mock actual: se oculta tras un flag fácil de apagar.
- `Configuracion (admin)`: el CRUD real de talleres/servicios existe en el back (PUT/POST/DELETE), pero las pantallas de admin no implementan forms de write en esta entrega → se conservan mocks con `Snackbar "Próximamente"`; texto del Snack cambia de silencioso a explícito.
- `TecnicoPerfil / PerfilCliente` (datos del usuario): se **resuelven sin backend** — persistir `LoginResponse` en `TokenStore` al login (§2). Placeholder vacío si la sesión antigua no tiene las claves; endpoint `auth/me` solo si anexo A lo confirma (ítem 2.1 del back).

**C. Sin backend, se reemplaza el mock por data real de otra tabla:**
- `DetalleTaller`: datos reales vía `TallerDao.getById(tallerId)` (arg de navegación) + lista `servicios` del taller **no existe por taller** en el modelo del back (servicios globales); se muestran `getServicios()` globales en el layout actual (los grupos "=Express"/"=Diagnóstico" de `addServicio` pasan a poblar desde los Servicios reales). Mapa (`btnMapas`) sigue vacío: nunca se implementó, no es regresión.
- `Reserva` (3 pasos): servicios/vehículos reales (lotes C/D); la **creación** de la cita pasa a `POST /api/citas` (existe en el spec back, §3: CRUD completo de las 5 entidades). Confirmación final (ReservaPaso3) espera el `onSuccess` del callback antes de navegar.

Honestidad final: sin `data/fake/` las 6+ pantallas del grupo B quedarán funcionalmente incompletas (acciones write), y esa es la entrega acordada del plan (Lote 2 del back solo cubre anexo A); las del grupo A/C funcionan offline-first end-to-end.

---

## Verificación de este anexo

Criterio (idéntico al pedido): un `mobile-coder` puede agarrar cualquier lote (C–H) y poner la pantalla a punta sin preguntar: firma del repo (§1), patrón del Impl (§2), mapping de campos (§3), qué hace con cada `Callback` (§4), archivos exactos a tocar (§5 líneas verificadas por grep) y qué hacer cuando el back no existe (§6 con superficie exacta). Ningún lote toca un archivo de otro lote.
