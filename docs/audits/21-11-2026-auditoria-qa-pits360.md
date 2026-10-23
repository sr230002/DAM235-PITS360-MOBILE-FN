# Auditoría QA Integral — Pits360 (app Android + API Spring Boot)

**Fecha:** 21-11-2026 · **Tipo:** estática (código) + dinámica (emulador Pixel_10_Pro_XL, Android 17) · **Ejecutor:** orquestador DramosOrke con 3 subagentes de auditoría estática + MCP `mobile-next` y `neon`
**Entorno verificado:** API corriendo en `http://localhost:8080/api` (Spring Boot 4.1.1, Java 21, Neon `bitter-scene-11232996`/DB `pits360`), emulador `emulator-5554`, APK debug instalado.
**Nota de entorno:** la password real de los 3 usuarios demo es **`Usuario2026$`** (la reimprime `DataSeeder.asegurarSeed` en cada arranque). `docs/ESTADO-ACTUAL.md:91` dice `pits360` — **documento desactualizado**.

---

## 1. Flujos que funcionan correctamente (verificados en vivo)

| # | Flujo | Evidencia |
|---|---|---|
| 1 | Login de los 3 roles por campo `email` | `POST /auth/login` 200; UI redirige a home del rol correcto |
| 2 | Navegación/menús por rol | Cliente: 5 tabs (Inicio/Garaje/Citas/Talleres/Perfil) + drawer sin items admin; Técnico: 3 tabs (Ordenes/Taller/Perfil) + jornada; Admin: 5 tabs (Inicio/Solicitudes/Ordenes/Catalog./Config.) + drawer completo. Sin fugas de menú entre roles |
| 3 | Segmentación de datos | Cliente ve 8 vehículos (todos suyos en Neon: `usuario_id=1111…1111`) y 5 órdenes propias; Técnico ve exactamente sus 2 órdenes asignadas de 5 existentes (`tecnico_id=2222…2222`); Admin ve KPIs globales y las 8 citas |
| 4 | RBAC HTTP | 403 correcto con token de cliente en `GET /usuarios`, `POST /talleres`, `POST /citas/{id}/aprobar`, `GET /ordenes/tecnico/{ajeno}`; 403 con token técnico en `POST /vehiculos`; 401 sin token. `@PreAuthorize` activo en 30+ métodos |
| 5 | Local-first (lectura) | Garaje/Directorio/Perfil cargan desde Room sin red (modo avión activo) |
| 6 | Crear vehículo offline | `OFF-001` creado sin red → Room `estado_sincronizacion=PENDING_CREATE`, contador UI "Pendientes: 1" |
| 7 | Sincronización automática al reconectar | Al apagar modo avión, `registerNetworkCallback`→`SyncWorker.runNow`: Room pasa a `SYNCED`, Neon recibe el vehículo (9 totales, **0 duplicados**, `usuario_id` correcto). Indicador "Act: 21/11 19:39" |
| 8 | Imágenes remotas Cloudinary | `fotoUrl` de talleres y `adjunto.url` = `https://res.cloudinary.com/djqtf9mwo/…` dinámicos desde API; taxonomía `pits360/clientes/{uid}/vehiculos/{vid}` confirmada en BD |
| 9 | Skeleton/placeholder de imágenes | `ImagenRemota.java:39-66`: Coil con `placeholder(bg_skeleton)`, `error(fallbackRes)`, `crossfade`, null-safe |
| 10 | Tema claro/oscuro | `DayNight` + toggle in-app persistido (`theme_mode`, label "Tema claro"/"Tema oscuro" invierte correctamente, activity recrea); sigue al modo nocturno del sistema. 8 screenshots en `C:\Users\david\AppData\Local\Temp\opencode\pits360-audit\screens\` |
| 11 | Datos dinámicos en perfil técnico | "Beto Tecnico Demo", iniciales "BD", taller/turno real, stats reales (fix de la sesión 03-11 verificado vivo) |
| 12 | Logout | Limpia sesión y vuelve a login |

## 2. Errores críticos y bugs (con archivo, clase y traza)

### CRÍTICOS

| ID | Hallazgo | Ubicación | Traza/evidencia en vivo |
|---|---|---|---|
| E-01 | **`/auth/forgot-password` devuelve la clave temporal en claro en la respuesta**: cualquiera que conozca un email toma la cuenta. Sin verificación por correo | API `AuthController.java:80-86`, `AuthServicesImpl.java:128-141` | `POST /forgot-password {"email":"cliente@pits360.com"}` → `200 {message:"Contraseña temporal generada", data:{email, passwordTemporal:<12 chars>}}`. El login del cliente quedó roto hasta re-seed (tuve que reiniciar la API) |
| E-02 | **IDOR en `/adjuntos`**: lectura, borrado y subida sin chequeo de dueño. Un técnico lee adjuntos de vehículos ajenos; cualquier autenticado borra binarios de Cloudinary ajenos o escribe en carpetas `pits360/admin/catalogo` y órdenes de otros | API `AdjuntosControllers.java:43-72`, `AdjuntoServicesImpl.java:75-84,137-174` | Con token técnico: `GET /adjuntos/vehiculo/cccccccc-…-ccc1` (vehículo del cliente) → `200 data_count=1` |
| E-03 | **Password del login en texto claro en `SharedPreferences`** ("Recordar usuario" guarda también la password) | App `LoginFragment.java:35,226` (`remembered_password`) | Código estático; comentario `shortcut` ya lo admite |
| E-04 | **Clave Google Maps real versionada en la raíz del repo** (no está en `.gitignore`) | App `api-key-maps:1` (clave `AIzaSyBs…`, 39 chars) | Lectura directa del archivo |
| E-05 | **Login offline no funciona** pese al aviso "Modo offline disponible" en la propia pantalla | App `AuthRepositoryImpl.java:33`; `UsuarioLocalRepository.java:111-124` guarda hash local pero nadie lo usa | Modo avión + login → `tv_error`: "Error de red: Failed to connect to /10.0.2.2:8080" |

### MEDIOS

| ID | Hallazgo | Ubicación |
|---|---|---|
| E-06 | Sync push offline **solo para vehículos**: citas, cambio de contraseña y perfil no se encolan | App `CitaRepositoryImpl.java:119` (devuelve `SIN_CONEXION`), `PerfilClienteFragment.java:445`→`UsuarioRepositoryImpl.java:26-71` (PUT directo). Logcat 19:35:26: `PUT /perfil → ConnectException` sin cola |
| E-07 | Agendar cita offline bloqueado: slots de horario solo por API, sin cache ni cola | App `ReservaPaso2/3Fragment` + API `DisponibilidadController`; en vivo: "Sin conexión" en horarios con red cortada |
| E-08 | **Anti-duplicados incompleto**: el servidor ignora el UUID del cliente en create (ADR-8) y `vehiculos.placa` no tiene unique constraint → un reintento de sync tras timeout duplica vehículos. Citas sí protegidas: 409 + índice parcial `ux_citas_slot_activo` (verificado existe en Neon) | API `VehiculosServicesImpl.java:81`, `Vehiculo.java:35-37`; sin `Idempotency-Key`/upsert en todo el repo |
| E-09 | Tema oscuro con **6 tokens sin override night** (`text_on_warning`, `text_info`, `text_success_strong`, `text_action_strong`, `text_badge`, `status_success`) → textos ilegibles | App `values-night/colors.xml:1-26`; ejemplos: `fragment_tecnico_detalle_ot.xml:106,110` (texto ámbar `#78350C` sobre card `#1E293B`), `fragment_detalle_vehiculo.xml:77,846` |
| E-10 | Fallback de imagen offline: `bg_skeleton.xml:3` usa `#E6E8EB` claro fijo → destello blanco en dark mode. (Corregido tras revisión: las cards usan `item_vehiculo.xml:82-94` con `iv_foto` de **`144dp` fijo** — el "colapso a ~47px" inicialmente reportado era una tarjeta parcialmente recortada por el scroll, no un bug real; **retirado**) | App `drawable/bg_skeleton.xml:3` |
| E-11 | CORS `*` en todas las rutas | API `JwtFilter.java:132-138` |
| E-12 | Claves Firebase (`google-services.json:16-19`, `AIzaSyBu…`) versionadas; plugin google-services no aplicado (archivo inerte) | App raíz |
| E-13 | Contraseñas semilla hardcodeadas y **re-aplicadas en cada arranque** (`Usuario2026$`, `pits360`) — cualquier cambio manual se revierte | API `DataSeeder.java:59,83,136-144` |
| E-14 | JWT 30 min sin refresh token (REQ-03b incumplido); token en `SharedPreferences` plano | API `application.yml:42`, `JwtUtil.java:40-48`; App `TokenStore.java:24-31` |
| E-14b | **Enumeración de correos** en `forgot-password`: responde `404 "No existe una cuenta con ese correo"` cuando el email no existe (ligado a E-01, distinto vector) | API `AuthServicesImpl.java:132-134` |

### MENORES / UX

| ID | Hallazgo | Ubicación |
|---|---|---|
| E-15 | Body inválido devuelve **400 antes que 403** (la validación de argumentos corre antes que `@PreAuthorize`) — fuga menor de información de validación | API (comportamiento Spring observado en vivo con cliente→`POST /talleres`) |
| E-16 | KPI admin "Citas de Hoy 0" junto a lista "Próximas citas de hoy" con 8 citas — label incoherente | App `DashboardAdminFragment` |
| E-17 | `ORD-<año>-<count+1>` no atómico → colisión de `numero` en conversiones concurrentes | API `CitasServicesImpl.java:397-398` |
| E-18 | Botón "Volver" en pantalla root cierra la app al launcher (sin confirmación); la app siempre arranca en login (sin auto-login con token vigente) | App `MainActivity` nav |
| E-19 | `SyncWorker.doWork` evalúa pendientes antes de que termine el pull async (resultado prematuro); `cancel` no cancela el one-time `pits360_sync_now`; cola `ArrayDeque` muerta; push se ejecuta 2× por ciclo | App `SyncWorker.java:37-39,84,88-91`, `SyncRepository.java:55,119-124,364-368` |
| E-20 | Índice `ux_citas_slot_activo` existe solo en Neon (creado manualmente), **no hay DDL/`@UniqueConstraint` en el repo** → una BD nueva lo pierde | API `CitasServicesImpl.java:133` (solo comentario) |
| E-21 | `GET /adjuntos/vehiculo|orden/{id}` devuelven `List<Adjunto>` **crudo, fuera del envelope `ApiResponse`** que usa el resto de la API — inconsistencia de contrato para la app | API `AdjuntosControllers.java:57-66` |
| E-22 | Los fixes P0 #1/#2 rompen tests existentes que aseveran el comportamiento inseguro actual (`AuthControllerTest.java:33` espera `passwordTemporal` en la respuesta) — incluir su actualización en el cambio | API `src/test/**` |

## 3. Datos quemados (hardcoded) detectados

| Archivo:línea | Contenido | Severidad |
|---|---|---|
| `api-key-maps:1` | Clave Google Maps real en raíz | crítico (E-04) |
| `google-services.json:16-19` | Clave Firebase real | medio (E-12) |
| `LoginFragment.java:35,226` | Password persistida en claro | crítico (E-03) |
| API `DataSeeder.java:59,83` | Passwords `Usuario2026$`/`pits360` en fuente | medio (E-13) |
| `fragment_reserva_paso3.xml:445,467` | Desglose ficticio `$30.00`/`$15.00` sin `android:id` (nunca se actualiza; el total sí es real) | medio |
| `strings.xml:92` (`garaje_auxilio_sub`) | "Cobertura activa para **ambos vehículos**" — el usuario tiene 8; texto estático de maquetación | medio |
| `fragment_reserva_paso2.xml:243` | `"~45 min"` duración inventada sin id | bajo |
| `drawer_header.xml:23,32`, `fragment_login.xml:132`, `fragment_perfil_cliente.xml:717-1064` | Strings literales en layouts (rompe i18n) | bajo |
| `UsuarioLocalRepository.java:111-124` | SHA-256 sin sal para password local | medio |

**Verificado sin hallazgos:** adaptadores reescriben todos los placeholders de items (`OrdenAdapter`, `OrdenAdminAdapter`, `CitaAdminAdapter`, `SolicitudesFragment`, `DashboardAdminFragment`, `VehiculoAdapter`…); 0 credenciales/tokens en `java`; 0 hex sueltos en `layout/**` (todo pasa por `@color`); perfil técnico/cliente dinámicos; `~45 min` y desglose son los únicos restos del wizard.

## 4. Validación de rúbrica (resumen; detalle en informe de subagente T4)

**Cumplidos (con evidencia):** RBAC+JWT, registro/login, CRUD vehículos, garaje, catálogo real, agendar cita, admin aprueba/rechaza/convoca OT, asignación técnico, estados OT, avance cliente, notas técnico, Room+WorkManager, DAO, Web Services REST, UI/UX Figma.
**Parciales:** sync bidireccional (push solo vehículos), histórico por vehículo (pestaña estática), repuestos (sin UI de captura), alertas predictivas (umbral fijo `km>=45000`), kilometraje tras servicio (manual).
**Incumplidos / bloqueantes de nota:**
1. **R-4.5a (25%)**: API no desplegada en IaaS — corre en el PC (`10.0.2.2`/`192.168.0.100`). Solo Neon (DB) es nube.
2. **R-4.5c Play Store**: sin `signingConfigs` ni keystore; release además bloquearía HTTP (cleartext solo debug).
3. **REQ-03b refresh token** (E-14).
4. **R-3/R-5**: entregables (ZIP/video ≤5 min/presentación) y documento técnico no localizados en los repos.
5. `docs/auditoria-requisitos.md` desactualizado: 9 ítems que marca ❌ ya están ✅ (RBAC, catálogo, citas, conversión, workflow admin) — re-baselinar.

## 5. Sincronización "cada 1 minuto" — veredicto

**No existe un worker de 1 minuto y WorkManager no lo permite (mínimo 15 min).** Realidad verificada en código + ejecución:
- `SyncWorker.java:60-61`: periódico **15 min** con `NetworkType.CONNECTED`, `KEEP`.
- **Sync inmediata al reconectar**: `MainActivity.java:219-231` `registerDefaultNetworkCallback`→`onAvailable`→`SyncWorker.runNow` — en vivo: vehículo offline llegó a Neon en segundos tras reactivar red, sin duplicados.
- Botón manual "Sincronizar datos pendientes con la nube" en Perfil.
**Efecto práctico equivalente al requisito** (los pendientes se suben en cuanto hay red), pero si el tribunal exige literal "1 minuto", documentar el límite de plataforma o mover el empuje a un `Handler`/foreground service de 1 min (no recomendado por batería).

## 6. Plan de acción priorizado + código sugerido

### P0 — Seguridad (hacer antes de la defensa)

1. **`forgot-password`** — nunca devolver la clave temporal (helpers reales del repo):
```java
// AuthServicesImpl.java:128-141 → devolver solo confirmación
return HandlerResponse.ok(Map.of("email", email), "Si el correo existe, recibiras instrucciones");
// - cambiar el tipo de retorno a ApiResponse<Map<String,Object>> (hoy ApiResponse<ResetPasswordResultado>)
// - NO incluir passwordTemporal en la respuesta; ideal: token de un solo uso por email
// - responder igual exista o no el correo (hoy 404 "No existe una cuenta...", enumera cuentas — E-14b)
// - actualizar AuthControllerTest.java:33 (hoy ASEVERA la clave temporal en la respuesta)
```
2. **Cerrar IDOR de `/adjuntos`** — ownership en servicio (helpers reales del repo):
```java
// AdjuntoServicesImpl (vehiculo): antes de subir/listar/borrar
Vehiculo v = vehiculoRepository.findById(vehiculoId).orElseThrow(...);
boolean dueno = v.getUsuarioId().equals(currentUserId);            // id del token
boolean admin = "admin".equals(RoleAuthorities.rolAutenticado());  // helper real (RoleAuthorities.java:36-60)
if (!dueno && !admin) throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permisos para este recurso");
// orden: solo dueno de la orden o tecnico asignado; DELETE: solo dueno o admin.
// Controladores: categorias ADMIN_* → @PreAuthorize("hasRole('ADMIN')")
// (el auth general ya lo impone SecurityConfig.java:63; isAuthenticated() redundante).
```
3. **Clave Maps**: rotarla en Google Cloud, restringir por package+SHA-1, mover a `local.properties` (leerla en `build.gradle.kts` como ya hace `MAPS_API_KEY`) y **borrar `api-key-maps` del repo + gitignore**. Lo mismo para `google-services.json` (o aplicar/restringir).
4. **Password recordada**: guardar solo el email; o `EncryptedSharedPreferences` si se exige recordar password.

### P1 — Rúbrica/nota

5. Desplegar API en IaaS (Render/Railway/Fly.io — Boot 4 + Neon funcionan) con HTTPS y cambiar `RetrofitClient.java:14-20` (un solo `BASE_URL` remoto).
6. Firmar release (`signingConfigs` + keystore) y preparar ficha Play Store.
7. Refresh token (o subir expiración + renovación silenciosa en `TokenStore`).
8. **Idempotencia de sync**: aceptar el UUID del cliente en create (`POST` con `id`; upsert por id) o header `Idempotency-Key`; añadir DDL del índice `ux_citas_slot_activo` al repo (migration/V1__init.sql) y unique en `vehiculos.placa` si se desea.

### P2 — Funcionales/UX

9. Cola offline para citas y notas: replicar el patrón `estado_sincronizacion` de `VehiculoEntity` en `CitaEntity`/`orden_eventos` + push en `SyncRepository.pushPendingChanges()`.
10. Poblar "Historial OT" (`fragment_detalle_vehiculo.xml:204`) con `GET /ordenes/vehiculo/{id}` (endpoint ya existe y el fragment ya tiene `OrdenRepository` inyectado sin usar).
11. Repuestos: habilitar `TecnicoDetalleOtFragment.java:61-65` (`GONE`) + UI de captura del campo `trabajos`.
12. `values-night/colors.xml`: añadir los 6 tokens con versiones legibles (`text_on_warning` → `#FDE68A` etc.).
13. Imágenes: fijar alto del `iv_foto` (placeholder con dimensión fija) y cambiar `bg_skeleton.xml:3` a `@color/bg_subtle`.
14. Limpiar quemados: poblar/eliminar desglose `$30/$15`, `~45 min` y `garaje_auxilio_sub`; mover strings literales a `strings.xml`.
15. Docs: actualizar `docs/auditoria-requisitos.md` (9 ítems ❌→✅) y `docs/ESTADO-ACTUAL.md:91` (password real `Usuario2026$`), dejar constancia del estado RBAC real (30+ `@PreAuthorize`, ya NO es ADR-6 "solo auth").

## 7. Artefactos y estado del entorno tras la auditoría

- Screenshots dark/light (8): `C:\Users\david\AppData\Local\Temp\opencode\pits360-audit\screens\`.
- DB Room extraída de evidencia: `C:\Users\david\AppData\Local\Temp\opencode\pits360-audit\pits360.db`.
- **Datos de prueba que quedaron en Neon**: vehículo `OFF-001` (Nissan Sentra 2021, 5000 km) del cliente demo — decidir si borrar (no lo eliminé: regla de no-destructivo).
- La API **fue reiniciada** al final (para restaurar la password del cliente tras la prueba E-01); login demo verificado OK con `Usuario2026$`.
- Emulador: arrancar con `$env:ANDROID_SDK_ROOT="C:\Users\david\AppData\Local\Android\Sdk"` (la variable global apunta a `C:\Android\sdk` inexistente).
- Nota: el árbol de trabajo tiene ~20 archivos `M` sin commitear; esta auditoría refleja el working tree, no `HEAD`.
