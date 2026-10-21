# Auditoría de requisitos — Pits360

> ## RE-BASELINE 21-11-2026 (esta sección manda; el resto del documento es histórico del 17-10)
>
> Verificado con código + ejecución real en emulador + Neon. Fuente completa: `docs/audits/21-11-2026-auditoria-qa-pits360.md`.
>
> | ID | Requisito | Veredicto actual | Evidencia (21-11) |
> |---|---|---|---|
> | REQ-01 | App nativa | ✅ | Igual que 17-10 |
> | REQ-02 | RBAC 3 roles + JWT | ✅ | `@PreAuthorize` en 35 métodos; probado en vivo: 403 cruzados correctos (`/usuarios`, `POST /talleres`, `/citas/aprobar`, `/ordenes/tecnico` ajeno, `/adjuntos` ajenos tras fix E-02) |
> | REQ-03 | Registro/login JWT | ✅ | 3 roles loguean en vivo; forgot-password ya no filtra clave ni enumera emails (fix 21-11); refresh token sigue pendiente (REQ-03b) |
> | REQ-04 | Alta de vehículos | ✅ | Probado en vivo (también offline → sync automática) |
> | REQ-05 | Editar/eliminar vehículos | ✅ | `DetalleVehiculoFragment` ya usa `VehiculoRepositoryImpl` (fix de sesiones previas); probado en E2E 17-10 |
> | REQ-06 | Listar vehículos | ✅ | Room + API; probado en vivo |
> | REQ-07 | Catálogo talleres/servicios | ✅ | Sin `Fake*` en el árbol; Directorio/Talleres leen API+Room; probado en vivo |
> | REQ-08 | Express vs Diagnóstico | ✅ | `Servicio.categoria/precio/duracion` reales; filtros en `CatalogoFragment` |
> | REQ-09 | Agendar cita completa | ✅ (solo online) | Wizard real 1-3 con slots de API; probado en vivo hasta confirmación (offline bloqueado: sin cola de citas — P2) |
> | REQ-10 | Disponibilidad/cupos | 🟡 | 1 cita por franja (índice único `ux_citas_slot_activo` verificado en Neon) + 409; sin cupos por técnico (shortcut documentado) |
> | REQ-11 | Admin aprueba/rechaza | ✅ | Solicitudes con aprobar/rechazar/convertir reales; E2E 17-10 + endpoints probados |
> | REQ-12 | Conversión cita→OT | ✅ | `POST /citas/{id}/convertir` real (ORD-2026-0003 en smoke 17-10) |
> | REQ-13 | Asignar técnico | ✅ | `POST /ordenes/{id}/asignar-tecnico` (valida rol y taller) |
> | REQ-14 | Estados OT | ✅ | Workflow completo (`RECIBIDA→…→FINALIZADA/CANCELADA`) |
> | REQ-15 | Cliente ve avance | ✅ | MisOrdenes + timeline de eventos reales |
> | REQ-16 | Técnico consulta/actualiza OT | 🟡 | Avance + notas reales; repuestos/evidencia sin UI de captura (P2) |
> | REQ-17 | Histórico por vehículo | 🟡 | API `GET /ordenes/vehiculo/{id}` lista; pestaña UI "Historial OT" aún estática (P2) |
> | REQ-18 | Alerta próximo mantenimiento | 🟡 | Badge/progreso calculado por km (en vivo: 95% crítico, ~500 km); umbral fijo, no predictivo (P2) |
> | REQ-19 | Room + sync automática | ✅ | Vehículos push offline→`SYNCED` verificado en vivo, 0 duplicados; push de citas pendiente (P2). Worker real 15 min + sync inmediata al reconectar (WorkManager no permite 1 min) |
>
> **Resumen actualizado:** 15 CUMPLEN · 4 PARCIALES (REQ-10, 16, 17, 18) · 0 NO CUMPLEN · bloqueantes no funcionales: IaaS (25%), Play Store, refresh token · ENT-01/02/03 siguen NO VERIFICABLES (entregables del usuario).
> **Fixes 21-11 aplicados:** forgot-password sin clave/enumeración, IDOR `/adjuntos` cerrado, `PUT /usuarios/{id}` acepta `rol` (promover admin), password no persistida en app, 7 tokens night, quemados del wizard, `api-key-maps` fuera del repo (rotar clave en GCP).

---

- **Fecha original:** 17-10-2026
- **Fuente:** guía de la asignatura `DAM235 - PITS360 - SR23002 + IC23005.pdf` (extraída a texto vía Word COM; las imágenes del apartado "Diseño de UI por módulos" no se recuperaron).
- **Proyectos auditados:**
  - App Android: `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO`
  - API REST: `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO-API`
- **Metodología:** veredicto con evidencia reproducible (ruta de archivo + línea, endpoint HTTP, comando de test). Si no hay evidencia directa, el veredicto es **NO VERIFICABLE**.

---

## Módulo 1 — Seguridad y control de acceso (RBAC + JWT)

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-01 | App móvil nativa Android Studio llamada Pits360 | ✅ CUMPLE | Proyecto `:app`, package `com.dramos.pits360`, `MainActivity.java`, AGP 9.2.1, `compileSdk 36.1`, `minSdk 24`. | — |
| REQ-02 | Autenticación y autorización por roles con JWT para 3 perfiles (Cliente, Técnico, Administrador de Taller) | 🟡 PARCIAL | `AuthController.java:47-66` expone `POST /api/auth/login`, `POST /api/auth/register`, `POST /api/auth/verify-token`, `POST /api/auth/logout`. `AuthRepositoryImpl.java` consume login/register. `RoleFragment.java` permite seleccionar rol en la app. `SecurityConfig.java` exige `authenticated()` para todo excepto `/auth/**`. **Sin embargo, no se verificó autorización por rol en endpoints específicos** (solo autenticación genérica). | Auditar/Implementar `@PreAuthorize` o checks de rol en endpoints administrativos/técnicos. |
| REQ-03 | Registro e inicio de sesión con validación de credenciales y emisión de tokens JWT | ✅ CUMPLE | `AuthController.java:47`, `AuthServicesImpl.java`, `JwtUtil.java:4`, `TokenStore.java:6` en la app. Tests: `AuthServicesImplTest.java` (5 tests), `JwtUtilTest.java` (4 tests). | — |

## Módulo 2 — Garaje Virtual (gestión de vehículos)

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-04 | Cliente puede registrar vehículos (Marca, Modelo, Año, Placa, Tipo de Combustible, Kilometraje) | ✅ CUMPLE | `AnadirVehiculoFragment.java:67-68` usa `VehiculoRepositoryImpl` + `AdjuntoRepositoryImpl`. `VehiculosControllers.java:56` `POST /api/vehiculos`. `Pits360Api.java:39` declara `POST vehiculos`. | — |
| REQ-05 | Cliente puede editar y eliminar vehículos | 🟡 PARCIAL | API: `VehiculosControllers.java:64` `PUT /api/vehiculos/{id}` y `:72` `DELETE /api/vehiculos/{id}`. **App:** `DetalleVehiculoFragment.java:35` usa `FakeVehiculoRepository`; no llama a PUT/DELETE. | Conectar `DetalleVehiculoFragment` a `VehiculoRepositoryImpl` y agregar editar/eliminar. |
| REQ-06 | Listar vehículos del cliente | ✅ CUMPLE | `GarajeFragment.java:40` + `GarajeViewModel.java:14` usan `VehiculoRepositoryImpl` (API + cache Room). `VehiculosControllers.java:44` `GET /api/vehiculos`. | — |

## Módulo 3 — Catálogo de servicios y talleres

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-07 | Listado de talleres con servicios disponibles | ❌ NO CUMPLE | `DirectorioFragment.java:39` usa `FakeTallerRepository`. `DetalleTallerFragment.java:24` datos hardcoded. API tiene `GET /api/talleres` y `GET /api/servicios`, pero la app no los usa. | Implementar `TallerRepositoryImpl`/`ServicioRepositoryImpl` y conectar ambas pantallas. |
| REQ-08 | Servicios Express (precio/tiempo fijo) y Diagnóstico/Revisión (tiempo/costo variable) | ❌ NO CUMPLE | No se encontró campo `tipo` distintivo en `Servicio` ni lógica de precio variable. `ServiciosControllers.java` CRUD genérico. | Definir e implementar el campo `tipo` y las reglas de negocio en API + app. |

## Módulo 4 — Agendamiento de citas

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-09 | Cliente agenda cita: vehículo, taller, servicio, fecha y hora | ❌ NO CUMPLE | `ReservaPaso1/2/3Fragment` + `ReservaViewModel.java:42-43` usan `FakeVehiculoRepository` + `FakeServicioRepository`. API `CitasControllers.java:56` `POST /api/citas` existe pero no se consume. | Implementar `CitaRepositoryImpl` y conectar el wizard de reserva a `POST /api/citas`. |
| REQ-10 | Validación de disponibilidad de mecánicos y cupos | ❌ NO CUMPLE | No se encontró lógica de cupos, calendario ni asignación de mecánicos en la API ni en la app. | Diseñar e implementar validación de disponibilidad. |
| REQ-11 | Admin aprueba/rechaza solicitudes de cita | ❌ NO CUMPLE | `SolicitudesFragment.java:28,46-50` muestra 3 solicitudes hardcoded. No existe endpoint de aprobación/rechazo. | Crear endpoints y conectar la pantalla. |

## Módulo 5 — Órdenes de Trabajo (OT)

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-12 | Conversión de cita a OT | 🟡 PARCIAL | `OrdenesControllers.java:56` `POST /api/ordenes` permite crear OT, pero **no existe endpoint ni lógica explícita de conversión desde una cita**. `DetalleOtAdminFragment.java:27,29` datos hardcoded. | Agregar endpoint `POST /api/citas/{id}/convertir` o campo `citaId` en `POST /api/ordenes`; conectar pantalla admin. |
| REQ-13 | Asignación de técnico a OT | 🟡 PARCIAL | `Orden` tiene campo(s) que podrían usarse para `tecnicoId`; `OrdenesControllers.java:64` `PUT /api/ordenes/{id}`. No se verificó uso real en la app (`DetalleOtAdminFragment` hardcoded). | Confirmar campo `tecnicoId` y conectar asignación. |
| REQ-14 | Control de estados: Recibido, En Proceso, Finalizado, Entregado, Cancelado | 🟡 PARCIAL | API `PUT /api/ordenes/{id}` permite actualizar estado. Enum de estados no verificado en API. En app `FakeOrdenRepository` y estados hardcoded en `DetalleOtAdminFragment`. | Definir enum de estados en API + app y exponerlo en los endpoints. |
| REQ-15 | Cliente visualiza avance de su vehículo | 🟡 PARCIAL | `MisOrdenesFragment.java:51` + `DetalleOtClienteFragment.java:36` usan `FakeOrdenRepository`. API `GET /api/ordenes` existe. | Implementar `OrdenRepositoryImpl` y conectar pantallas cliente. |
| REQ-16 | Técnico consulta OT asignadas y actualiza avances/notas | ❌ NO CUMPLE | `TecnicoOrdenesFragment.java:50` y `TecnicoDetalleOtFragment.java:45` usan `FakeOrdenRepository`. No hay endpoint `GET /api/ordenes/tecnico/{id}`. | Crear endpoint/filtro por técnico y conectar pantallas. |

## Módulo 6 — Histórico de servicios y sincronización DAO

| ID | Requisito | Veredicto | Evidencia | Acción necesaria |
|---|---|---|---|---|
| REQ-17 | Histórico por vehículo: fecha, taller, técnico, kilometraje, repuestos/trabajos | ❌ NO CUMPLE | No existe endpoint de histórico. `DetalleVehiculoFragment` usa fake y no muestra historial. | Crear endpoint + pantalla/resumen. |
| REQ-18 | Alertas de próximo mantenimiento (fecha/kilometraje estimado) | ❌ NO CUMPLE | No se encontró lógica de alertas ni cálculo de próximo servicio. | Implementar cálculo y notificación/local alerta. |
| REQ-19 | Persistencia local Room + sincronización automática con API REST | 🟡 PARCIAL | `AppDatabase.java`, DAOs (`VehiculoDao`, `OrdenDao`, `CitaDao`, `TallerDao`, `ServicioDao`), `SyncRepository.java:25,37`, `SyncWorker.java:16,46` (15 min). **Solo se verificó sincronización real para vehículos**; el resto de tablas dependen de repos fake. | Extender `SyncRepository` para citas/órdenes/talleres/servicios al conectar sus repos reales. |

## Fuera de alcance (documento guía)

| ID | Elemento | Estado en el código | Nota |
|---|---|---|---|
| FAA-01 | Pasarela de pagos online | No aplica | El pago se registra como "Pago en caja/Efectivo/Transferencia" (`PagoSheetFragment.java:32` y hardcoded en `DetalleOtAdminFragment`). |
| FAA-02 | Geolocalización GPS/mapa en tiempo real | No aplica | Dirección textual + posible enlace a Maps/Waze no verificado. |
| FAA-03 | Chat interno en vivo | No aplica | Reemplazado por actualización de estado/ notas en la OT. |
| FAA-04 | Facturación electrónica | No aplica | Fuera de alcance. |

## Requisitos de entrega (no verificables automáticamente)

| ID | Entregable | Veredicto | Evidencia / acción del usuario |
|---|---|---|---|
| ENT-01 | Documento de proyecto GT02 | ⚠️ NO VERIFICABLE | El PDF de la guía existe; la memoria del proyecto no se revisó. |
| ENT-02 | Repositorio Git con historial de commits | ⚠️ NO VERIFICABLE | El workspace no es un repositorio Git (`git status` falla: "not a git repository"). El usuario debe inicializar/commit/push. |
| ENT-03 | Demo funcional | ⚠️ NO VERIFICABLE | Depende de finalizar los módulos y desplegar API/app. |

## Resumen ejecutivo

- **Cumplen (4):** REQ-01, REQ-03, REQ-04, REQ-06.
- **Parciales (6):** REQ-02, REQ-05, REQ-12, REQ-13, REQ-14, REQ-15, REQ-19.
- **No cumplen (9):** REQ-07, REQ-08, REQ-09, REQ-10, REQ-11, REQ-16, REQ-17, REQ-18.
- **No verificables (3):** ENT-01, ENT-02, ENT-03.

**Ruta crítica para cerrar la evaluación:** conectar catálogo de talleres/servicios (REQ-07/08), agendamiento real (REQ-09/10/11), flujo técnico de OT (REQ-16) y histórico/alertas (REQ-17/18). Sin estos, el proyecto no cumple los objetivos específicos 2-4 de la guía.
