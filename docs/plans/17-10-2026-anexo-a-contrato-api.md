# ANEXO A — Contrato de endpoints nuevos de la API (cierre Pits360)

- **Fecha:** 17-10-2026 · **Ítem:** 1.1 del `17-10-2026-plan-cierre-proyecto-pits360.md`
- **Alcance:** diseño puro; ninguna línea de código se implementa en este anexo.
- **Base verificada:** 7 controllers, 41 endpoints existentes, envelope `ApiResponse{data,message,method}`, ADR-1..ADR-12 (`16-10-2026-spec-pits360-api.md`), entidades peladas sin DTO (ADR-10), ids UUID String(36) generados por servidor (ADR-8), `ddl-auto: update` (ADR-3), autorización solo por autenticación (ADR-6), sin ownership (ADR-7).
- **Regla global:** todo endpoint nuevo sigue el patrón del recurso existente (controller `@RequestMapping`, service interface + impl `@Transactional`, repository Spring Data, `ApiException` para 404/409, `HandlerResponse` para 201/borrado, envelope siempre). No se inventan rutas si un CRUD existente ya cubre el caso (se reusa con campos nuevos).

---

## 0. Convenciones aplicables (no se repiten en cada fila)

- **Base URL:** `http://host:8080/api/` (context-path `/api`). Todos los endpoints nuevos requieren `Authorization: Bearer <jwt>` (401 si ausente/inválido).
- **Envelope:** toda respuesta con cuerpo es `{ "data": <payload|null>, "message": "...", "method": "GET|POST|..." }`.
- **IDs:** UUID String(36) generados por el servidor en POST; el cliente nunca los envía (ADR-8).
- **Fechas/horas:** `fecha` = `yyyy-MM-dd`, `hora` = `HH:mm` (varchar, ADR-9).
- **Roles:** `cliente | tecnico | admin`. ADR-6 = solo autenticación en esta entrega; los endpoints documentan el rol *intencionado* (no se fuerza con `@PreAuthorize`). 403 no se emite hoy (fuera de alcance).
- **Estados de `Cita`:** `PROGRAMADA` (solicitud pendiente) · `CONFIRMADA` (aprobada) · `CANCELADA` (rechazada) · `CONVERTIDA` (ya tiene OT).
- **Estados de `Orden`:** `RECIBIDO` · `EN_PROCESO` · `FINALIZADO` · `ENTREGADO` · `CANCELADO`.
- **Errores:** 400 validación (`@Valid`/`@Validated`) · 401 token · 404 no existe · 409 conflicto (duplicado, estado inválido, ya convertida) · 413 solo multipart/adjuntos · 500 inesperado. 403/413 = N/A en los endpoints JSON nuevos.

---

## 1. Resumen de endpoints nuevos (índice)

| # | Método | Ruta | Rol intencionado | Pantalla(s) que lo consumen |
|---|---|---|---|---|
| E1 | GET | `/api/auth/me` | cualquiera autenticado | PerfilCliente, TecnicoPerfil (y admin Configuración) |
| E2 | GET | `/api/usuarios` (query `?rol=`) | admin | DetalleOtAdmin (lista de técnicos para asignar), Configuración |
| E3 | GET | `/api/usuarios/{id}` | admin/técnico | DetalleOtAdmin, TecnicoDetalleOt |
| E4 | GET | `/api/citas` (query `?estado=` opcional) | admin | Solicitudes (filtro Pendiente/Aprobada/Rechazada) |
| E5 | POST | `/api/citas/{id}/aprobar` | admin | Solicitudes (botón Aprobar) |
| E6 | POST | `/api/citas/{id}/rechazar` | admin | Solicitudes (botón Rechazar) |
| E7 | POST | `/api/citas/{id}/convertir` | admin | OrdenesAdmin / DetalleOtAdmin ("Convertir cita en OT") |
| E8 | GET | `/api/ordenes/vehiculo/{vehiculoId}` | cliente | DetalleVehiculo (histórico), MisOrdenes |
| E9 | GET | `/api/ordenes/tecnico/{tecnicoId}` | técnico | TecnicoOrdenes (sus OT asignadas) |
| E10 | (reusa) PUT | `/api/ordenes/{id}` con campos nuevos | admin/técnico | DetalleOtAdmin, TecnicoDetalleOt (estado, técnico, notas, trabajos, avance, cobro) |

Los endpoints E4–E9 son **nuevos**. E10 no es endpoint nuevo: reusa el PUT existente con campos nuevos en `Orden` (ver §3 y §4).

---

## 2. Especificación por endpoint

### E1 — `GET /api/auth/me`

- **Rol:** cualquiera autenticado. **Pantalla:** `PerfilClienteFragment`, `TecnicoPerfilFragment` (y admin).
- **Request:** sin body. Header `Authorization: Bearer`.
- **Response 200:** `{ "data": { "id": "uuid", "nombre": "Ana Cliente Demo", "email": "cliente@pits360.com", "rol": "cliente", "token": null }, "message": "Perfil obtenido", "method": "GET" }`
  - Se reusa el DTO existente `AuthResponse` (backend) / `LoginResponse` (app): mismos 5 campos; `token` va `null` (la app ya tiene el token en `TokenStore`).
- **Errores:** 401 (sin token / token inválido). 404 si el usuario del token ya no existe.
- **Archivos API (modificar):** `controllers/AuthController.java` (método `me()` con `currentEmail()`), `services/AuthServices.java` (añadir `AuthResponse me(String email)`), `implementations/AuthServicesImpl.java` (lookup por email + mapeo a `AuthResponse`).
- **Archivos app (modificar):** `data/api/Pits360Api.java` (`@GET("auth/me") Call<ApiResponse<LoginResponse>> getMe()`), `data/AuthRepositoryImpl.java` (guardar perfil), `data/api/TokenStore.java` (claves ya previstas en anexo B §2).
- **Entidad/DDL:** sin cambios (lee `usuarios`).

### E2 — `GET /api/usuarios` (query opcional `rol`)

- **Rol intencionado:** admin. **Pantalla:** `DetalleOtAdminFragment` (selector de técnico), `ConfiguracionFragment`.
- **Request:** `?rol=tecnico` (opcional; si omite, devuelve todos). Valores válidos: `cliente|tecnico|admin`.
- **Response 200:** `{ "data": [ { "id": "uuid", "nombre": "Beto Tecnico Demo", "email": "tecnico@pits360.com", "rol": "tecnico" } ], "message": "OK", "method": "GET" }`. `passwordHash` **nunca** sale (ver §3).
- **Errores:** 400 si `rol` no es uno de los 3 valores. 401.
- **Archivos API (crear):** `controllers/UsuariosControllers.java`, `services/UsuariosServices.java`, `implementations/UsuariosServicesImpl.java`. **Modificar:** `repositories/UsuarioRepository.java` (añadir `List<Usuario> findByRol(String rol)` y `Optional<Usuario> findByEmail(String email)` si no existe; verificar con grep).
- **Archivos app:** opcional en esta entrega (Configuración queda mock, anexo B §6.B); si se conecta, añadir `@GET("usuarios")` a `Pits360Api`.
- **Entidad/DDL:** modificar `entities/Usuario.java` → añadir `@JsonIgnore` sobre `passwordHash` (sin columna nueva).

### E3 — `GET /api/usuarios/{id}`

- **Rol intencionado:** admin/técnico. **Pantalla:** `DetalleOtAdminFragment`, `TecnicoDetalleOtFragment`.
- **Response 200:** `{ "data": { "id": "uuid", "nombre": "...", "email": "...", "rol": "tecnico" }, ... }`.
- **Errores:** 404 si no existe. 401.
- **Archivos API:** mismo controller/servicio/impl de E2 (método `getById`).
- **Entidad/DDL:** sin cambios (reusa §3).

### E4 — `GET /api/citas` (query opcional `estado`)

- **Rol intencionado:** admin (Solicitudes) y cliente. **Pantalla:** `SolicitudesFragment` (filtro por estado), `Reserva` (disponibilidad, futuro).
- **Request:** `?estado=PROGRAMADA` (opcional; si omite, todas).
- **Response 200:** `{ "data": [ { "id": "uuid", "fecha": "2026-10-20", "hora": "09:00", "estado": "PROGRAMADA", "vehiculoId": "uuid", "tallerId": "uuid" } ], ... }` (lista vacía `[]` si no hay).
- **Errores:** 400 si `estado` no es uno de los 4 valores. 401.
- **Archivos API (modificar):** `controllers/CitasControllers.java` (`getAll(@RequestParam(required=false) String estado)`), `services/CitasServices.java` (`List<Cita> getAll(String estado)`), `implementations/CitasServicesImpl.java` (filtrar en memoria o `findByEstado`), `repositories/CitaRepository.java` (añadir `List<Cita> findByEstado(String estado)`).
- **Archivos app:** `Pits360Api.getCitas()` ya existe; ampliar a `getCitas(@Query("estado") String estado)` (opcional). Anexo B §2/§3.
- **Entidad/DDL:** sin cambios en `Cita`.

### E5 — `POST /api/citas/{id}/aprobar`

- **Rol intencionado:** admin. **Pantalla:** `SolicitudesFragment` (botón Aprobar).
- **Request:** sin body. (El id va en path.)
- **Response 200:** `{ "data": { "id": "uuid", ..., "estado": "CONFIRMADA" }, "message": "Cita aprobada", "method": "POST" }`.
- **Errores:** 404 si la cita no existe. 409 si el estado actual no es `PROGRAMADA` (ya aprobada/rechazada/convertida). 401.
- **Archivos API (modificar):** `controllers/CitasControllers.java` (`@PostMapping("/{id}/aprobar")`), `services/CitasServices.java` (`Cita aprobar(String id)`), `implementations/CitasServicesImpl.java` (validar estado PROGRAMADA → CONFIRMADA, save).
- **Archivos app:** opcional (Solicitudes queda mock esta entrega, anexo B §6.B); si se conecta, añadir `@POST("citas/{id}/aprobar")`.
- **Entidad/DDL:** sin cambios.

### E6 — `POST /api/citas/{id}/rechazar`

- **Rol intencionado:** admin. **Pantalla:** `SolicitudesFragment` (botón Rechazar).
- **Request:** sin body.
- **Response 200:** `{ "data": { ..., "estado": "CANCELADA" }, "message": "Cita rechazada", "method": "POST" }`.
- **Errores:** 404 si no existe. 409 si estado ≠ `PROGRAMADA`. 401.
- **Archivos API:** mismo patrón que E5 (método `rechazar`).
- **Entidad/DDL:** sin cambios.

### E7 — `POST /api/citas/{citaId}/convertir`

- **Rol intencionado:** admin. **Pantalla:** `OrdenesAdminFragment` / `DetalleOtAdminFragment` ("Convertir cita en OT").
- **Request:** body **opcional** `Orden` (se ignoran `id`, `vehiculoId`, `tallerId`, `fecha`; el servidor los toma de la `Cita`). Campos aprovechables del body: `numero` (si viene en blanco, el servidor genera `ORD-YYYY-NNNN`), `tecnicoId`, `total` (default `0.0`), `nota`, `trabajos`, `metodoPago`, `avance`. Si no hay body, todos default.
  - Ejemplo: `{ "tecnicoId": "uuid-tecnico", "total": 57.50, "nota": "Revisión completa" }`
- **Response 201:** `{ "data": { "id": "uuid-nuevo", "numero": "ORD-2026-0003", "estado": "RECIBIDO", "vehiculoId": "<de la cita>", "tallerId": "<de la cita>", "fecha": "<fecha de la cita>", "total": 57.50, "tecnicoId": "uuid-tecnico", "citaId": "<citaId>", "nota": "Revisión completa", "trabajos": null, "metodoPago": null, "avance": 0 }, "message": "Orden creada a partir de la cita", "method": "POST" }`
- **Errores:** 404 si la cita no existe. 409 si la cita ya está `CONVERTIDA` o `CANCELADA`. 400 si el body no valida. 401.
- **Efectos:** la `Cita` pasa a estado `CONVERTIDA`.
- **Archivos API (modificar):** `controllers/CitasControllers.java` (`@PostMapping("/{id}/convertir")`), `services/CitasServices.java` (`Orden convertir(String citaId, Orden datos)`), `implementations/CitasServicesImpl.java` (lookup cita, validar estado, crear Orden con campos de la cita, marcar cita CONVERTIDA, save ambas en `@Transactional`).
  - `services/OrdenesServices.java` no cambia (la creación de la OT la orquesta `CitasServicesImpl` usando `OrdenRepository`).
- **Archivos app:** añadir `@POST("citas/{id}/convertir")` a `Pits360Api` (anexo B §3/§5).
- **Entidad/DDL:** requiere los campos nuevos de `Orden` (§4) y el campo `citaId`.

### E8 — `GET /api/ordenes/vehiculo/{vehiculoId}`

- **Rol intencionado:** cliente. **Pantalla:** `DetalleVehiculoFragment` (histórico), `MisOrdenesFragment` (filtro por vehículo).
- **Response 200:** `{ "data": [ { "id": "...", "numero": "...", "estado": "FINALIZADO", "vehiculoId": "uuid", "tallerId": "uuid", "fecha": "2026-10-10", "total": 89.9, "tecnicoId": "uuid", "citaId": null, "nota": null, "trabajos": null, "metodoPago": null, "avance": 100 } ], ... }` (lista vacía `[]` si no hay).
- **Errores:** 401. (No 404 aunque no haya órdenes: devuelve `[]`.)
- **Archivos API (modificar):** `controllers/OrdenesControllers.java` (`@GetMapping("/vehiculo/{vehiculoId}")`), `services/OrdenesServices.java` (`List<Orden> getByVehiculo(String vehiculoId)`), `implementations/OrdenesServicesImpl.java`, `repositories/OrdenRepository.java` (`List<Orden> findByVehiculoId(String vehiculoId)`).
- **Archivos app:** opcional (anexo B §6.A filtra localmente con Room); si se conecta, añadir `@GET("ordenes/vehiculo/{vehiculoId}")`.
- **Entidad/DDL:** requiere campos nuevos de `Orden` (§4).

### E9 — `GET /api/ordenes/tecnico/{tecnicoId}`

- **Rol intencionado:** técnico. **Pantalla:** `TecnicoOrdenesFragment`.
- **Response 200:** igual forma que E8, filtrado por `tecnicoId`.
- **Errores:** 401.
- **Archivos API:** mismo patrón (método `getByTecnico`), `repositories/OrdenRepository.java` (`findByTecnicoId`).
- **Archivos app:** añadir `@GET("ordenes/tecnico/{tecnicoId}")` si se conecta (lote 4).
- **Entidad/DDL:** requiere campos nuevos de `Orden` (§4).

---

## 3. Cambios en entidades (API) y `ddl-auto`

### `entities/Orden.java` — añadir campos (todos nullable salvo validaciones indicadas)

| Campo | Tipo Java | Columna DB | Validación | Motivo |
|---|---|---|---|---|
| `tecnicoId` | `String` | `tecnico_id varchar(36)` | ninguna (nullable) | Asignación de técnico (REQ-13) |
| `citaId` | `String` | `cita_id varchar(36)` | ninguna (nullable) | Trazabilidad cita→OT (REQ-12) |
| `nota` | `String` | `nota varchar(2000)` | ninguna | Notas del técnico/mecánico (REQ-16, FAA-03) |
| `trabajos` | `String` | `trabajos varchar(2000)` | ninguna | Repuestos/trabajos realizados (REQ-17) |
| `metodoPago` | `String` | `metodo_pago varchar(20)` | ninguna (valores `EFECTIVO\|TRANSFERENCIA\|CAJA`) | Cobro (FAA-01) |
| `avance` | `Integer` | `avance int` | `@Min(0) @Max(100)` (OnUpdate) | Avance del técnico (REQ-16) |

- Actualizar `update()` en `OrdenesServicesImpl` para copiar los 6 campos nuevos.
- `ddl-auto: update` crea las columnas al arrancar (ADR-3). Sin migración manual.
- **Seed (`DataSeeder`):** opcionalmente renombrar `COMPLETADA` → `FINALIZADO` en `ORD_2` para usar el nuevo vocabulario. Recomendado.

### `entities/Usuario.java` — añadir `@JsonIgnore` sobre `passwordHash`

- Sin columna nueva. Evita filtrar el hash en E2/E3/E1.

### `entities/Cita.java` — sin cambios de campos

- Solicitud se representa como `Cita` con `estado = PROGRAMADA`. No se añaden `clienteId`/`servicioId` en esta entrega (ver §4, YAGNI).

### App (anexo B §2/§3) — condicionado

- `data/entity/OrdenEntity.java`: añadir `tecnicoId, citaId, nota, trabajos, metodoPago, avance` + constructor. `AppDatabase` version `1 → 2` (migración destructiva ya aceptada, ADR-3).
- `data/model/Orden.java`: añadir los mismos campos para la UI.
- `data/api/Pits360Api.java`: ampliar llamadas (getMe, getUsuarios, getCitas con estado, aprobar/rechazar/convertir, getOrdenesByVehiculo, getOrdenesByTecnico). Anexo B §2 listaba solo 2; este anexo amplía el alcance.

---

## 4. Decisiones de diseño

1. **"Solicitud de cita" = estado `PROGRAMADA` en `Cita` (no nueva entidad).** Reusa la tabla `citas` y el CRUD existente; aprobar/rechazar/convertir solo cambian `estado`. YAGNI: no crear tabla `solicitudes` ni DTO. Justificación: la guía pide "aprobar/rechazar solicitudes" (REQ-11) y la cita ya es la solicitud; un estado basta.
2. **`clienteId`/`servicioId` NO se añaden a `Cita` en esta entrega.** La pantalla `Solicitudes` muestra "—" para cliente/servicio (anexo B §6.B). YAGNI: añadirlos obliga a tocar seed, Room, mapeos y la app; el valor real (nombre del cliente) no se resuelve sin un endpoint de usuarios por id que ya existe (E3) pero la cita no guarda el id. Decisión consciente: cliente/servicio quedan placeholder esta entrega. Si la guía exige mostrar el nombre real, upgrade: añadir `clienteId` a `Cita` + resolver con E3.
3. **Conversión cita→OT = `POST /api/citas/{id}/convertir`, orquestada en `CitasServicesImpl`.** Reusa `OrdenRepository` para crear la OT con `vehiculoId`/`tallerId`/`fecha` de la cita; marca la cita `CONVERTIDA`. No se crea un servicio `ConversionService` separado (ponytail: un método en el servicio existente). Justificación: evita una capa nueva y mantiene la transacción en un solo `@Transactional`.
4. **Notas y repuestos = campos de texto en `Orden` (`nota`, `trabajos`), no nueva entidad.** Ponytail: dos `varchar(2000)` resuelven "notas mecánicas" y "repuestos/trabajos" sin tabla nueva ni endpoints extra. YAGNI: no crear `OrdenNota`/`OrdenItem` ni CRUD de líneas. Upgrade si se necesita cantidad/precio por repuesto: crear entidad `OrdenItem` con su CRUD.
5. **Cobro = actualizar `Orden` existente (PUT) con `estado=ENTREGADO` + `metodoPago`, sin entidad `Pago`.** FAA-01 excluye pasarela online; el pago se registra en caja. YAGNI: no tabla `pagos`, no endpoint de cobro dedicado. El total ya vive en `Orden.total`. Justificación: un PUT con 2 campos más cubre el flujo de `PagoSheetFragment`.
6. **Avance del técnico = campo `avance` (0–100) en `Orden`, no checklist persistido.** La checklist de `TecnicoDetalleOtFragment` es UI local (tareas hardcoded); solo el porcentaje se persiste vía PUT. YAGNI: no tabla de tareas.
7. **Asignación de técnico / cambio de estado / notas / cobro reusan el PUT existente** (`/api/ordenes/{id}`) con los campos nuevos. No se crean endpoints dedicados. Justificación: el CRUD ya cubre la mutación; endpoints dedicados serían duplicación.
8. **Histórico por vehículo = `GET /api/ordenes/vehiculo/{vehiculoId}` (nuevo) en lugar de filtrar en cliente.** Más eficiente y claro que descargar todas las órdenes. La app aún puede filtrar localmente (anexo B §6.A) si prefiere offline-first.
9. **Técnicos para asignar = `GET /api/usuarios?rol=tecnico`** en lugar de hardcodear nombres. Reusa `usuarios` con `@JsonIgnore` en el hash.
10. **Alertas de próximo mantenimiento = cálculo en la app, sin endpoint nuevo.** Se deriva de `GET /api/ordenes/vehiculo/{id}` + `Vehiculo.kilometraje` + heurística local (último servicio > 6 meses o Δkm > 5000). YAGNI: no tabla de alertas ni job en el back. Upgrade: mover a push/notificación si la guía lo exige.
11. **Perfil propio = `GET /api/auth/me` reusando `AuthResponse`/`LoginResponse`.** No se crea DTO nuevo. El token va `null` en la respuesta (el cliente ya lo tiene).
12. **Autorización por rol NO se implementa** (ADR-6). Todos los endpoints nuevos exigen solo JWT válido. Fuera de alcance de esta entrega.

---

## 5. Orden de implementación (dependencias)

```
Fase 0 (sin dependencias, en paralelo):
  · E1 (auth/me)          → AuthController + AuthServices + Impl
  · E2/E3 (usuarios)      → UsuariosControllers + Services + Impl + @JsonIgnore en Usuario
  · E4 (citas ?estado)    → CitasControllers + Services + Impl + repo findByEstado

Fase 1 (depende de Fase 0 para el modelo de Orden):
  · §3 Orden: añadir 6 campos + update() en OrdenesServicesImpl + seed opcional
  · E8, E9 (ordenes/vehiculo, ordenes/tecnico) → OrdenesControllers + Services + Impl + repo

Fase 2 (depende de Fase 1: necesita Orden con citaId/tecnicoId y Cita con estados):
  · E5, E6 (aprobar/rechazar) → CitasControllers + Services + Impl
  · E7 (convertir)           → CitasServicesImpl (transacción cita+orden)

Fase 3 (app, depende de Fase 0–2):
  · Anexo B §2: ampliar Pits360Api + OrdenEntity/AppDatabase v2 + Orden model
  · Lotes C–H del anexo B (pantallas) con los endpoints nuevos
```

**Criterio de éxito global:** cada pantalla del inventario (25 destinos) tiene al menos un endpoint que la alimenta (existente o nuevo de este anexo); ningún endpoint queda sin consumidor documentado; `mvnw test` y `gradlew test` siguen verdes tras implementar.

---

## 6. Lo que queda explícitamente fuera (YAGNI)

- Pasarela de pagos online, GPS/mapa en tiempo real, chat interno, facturación electrónica (FAA-01..04).
- Paginación, refresh tokens, websockets, Flyway, tests E2E, despliegue cloud del back (spec §2).
- Autorización por rol en endpoints (ADR-6).
- Multi-tenancy/ownership de recursos (ADR-7).
- Entidad `Pago`, `OrdenItem`/`OrdenNota`, tabla `solicitudes`, checklist persistido, alertas en backend.
- Campos `clienteId`/`servicioId` en `Cita` (decisión 2).
- CRUD de usuarios (solo lectura E2/E3 + `/me`).
- Edición de perfil (PUT `/me`): la UI no la ofrece.
- Endpoint dedicado de cobro: reusa PUT `/api/ordenes/{id}`.