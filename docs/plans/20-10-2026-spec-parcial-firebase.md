# Spec — Parcial Pits360: Firestore vía API Spring + Android (Room + Retrofit)

- **Fecha:** 20-10-2026
- **App Android:** `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO` (Java, un módulo `:app`, paquete `com.dramos.pits360`)
- **API Spring:** `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO-API` (Spring Boot 4.1.1, Java 21, paquete `com.ues.dam.pits360`)
- **Plan asociado:** `docs/plans/20-10-2026-plan-parcial-firebase.md`
- **Guion del video:** `docs/plans/20-10-2026-guion-y-matriz-parcial-firebase.md`

---

## 0. SUPERSEDED

> **Este documento sustituye por completo la versión anterior del spec (20-10-2026).**
> La versión previa proponía **Firestore directo desde la app Android** (Firebase SDK,
> `google-services.json`, reglas en modo test, `secrets.xml`). Esa arquitectura queda
> descartada. La arquitectura vigente es la de la sección 2: **Firestore se escribe
> desde la API Spring con el Admin SDK; la app Android nunca ve Firestore.**

---

## 1. Intención

Cumplir los 5 criterios del parcial sin rediseñar Pits360 y **sin tocar los controladores**.
La app ya tiene 31 pantallas, 3 roles, Room y Retrofit. La API ya tiene 8 servicios con
JPA sobre PostgreSQL/Neon, JWT + BCrypt y Cloudinary. El parcial pide demostrar:

1. Splash de bienvenida (2–3 s).
2. Login + registro con validaciones exactas, "recordar usuario" y guardado local.
3. CRUD completo de una entidad (Vehículos) en local **y en la nube**.
4. Offline-first: guardar local y sincronizar después.
5. Mapa de Google con marcadores de talleres.

La nube del parcial es **Firestore**, pero el único proceso que escribe en Firestore es
**la API Spring** (Admin SDK con cuenta de servicio). La app sigue hablando HTTP con la API.

---

## 2. Arquitectura decidida

```
App Android (Room + Retrofit, SIN Firebase SDK)
        │  HTTP con Bearer JWT  (baseUrl http://10.0.2.2:8080/api/)
        ▼
API Spring Boot  (Admin SDK de Firestore)
        │  credenciales = cuenta de servicio JSON (ruta por variable de entorno)
        ▼
Cloud Firestore
```

Reglas de esta arquitectura (no negociables):

- Firestore es la **única** base de datos de la API. PostgreSQL/Neon queda **fuera de servicio**.
- El código JPA viejo **no se borra**: se desactiva con `@Profile("jpa")` para que compile
  y los 46 tests sigan verdes.
- Paquete nuevo en la API: **`com.ues.dam.integration.firebase`** (ruta
  `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase`).
- Imágenes: **siguen en Cloudinary**. Firestore guarda la URL, el `publicId` y los metadatos
  del adjunto.
- Credencial: cuenta de servicio JSON. La ruta se lee de una variable de entorno; el archivo
  nunca entra al repo.
- **Sin Firebase Auth.** La autenticación sigue siendo JWT + BCrypt, pero los usuarios se
  leen de Firestore.
- Reglas de Firestore: `allow read, write: if false`. El Admin SDK las ignora (va con la
  cuenta de servicio, no con la API key del cliente); la única puerta de entrada es la API.
- **La app NO añade Firebase SDK ni `google-services.json`.** El mapa usa
  `play-services-maps` + `SupportMapFragment`.

---

## 3. Alcance

### 3.1 API Spring

1. `FirebaseConfig`: inicializa `FirebaseApp`/`Firestore` desde el JSON de cuenta de
   servicio; falla rápido con mensaje claro si falta la variable de entorno.
2. `FirestoreRepository<T>` genérico con `findAll`, `findById`, `save`, `delete` y `findBy`.
3. 8 implementaciones nuevas en `com.ues.dam.integration.firebase.service` que implementan
   las interfaces de `com.ues.dam.pits360.services` **sin tocar las interfaces**.
4. `FirestoreUserDetailsService implements UserDetailsService` para que
   `AuthenticationManager` siga funcionando sin base relacional.
5. `FirestoreDataSeeder`: 3 usuarios demo, 2 talleres con coordenadas de San Salvador,
   4 servicios, 2 vehículos, 2 citas y 2 órdenes. Idempotente.
6. Desactivación de JPA con `@Profile("jpa")` en las 8 implementaciones viejas, en
   `CustomUserDetailServices` y en `DataSeeder`, más exclusiones de autoconfiguración en
   `application.yml` y un `application-jpa.yml` para poder volver atrás.
7. `Taller` gana `latitud` y `longitud`.

### 3.2 App Android

1. Splash a 2–3 s (hoy 5 s).
2. Validaciones exactas: email con `Patterns.EMAIL_ADDRESS`, password
   `^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,}$`, nombre `trim().length() >= 7`, confirmación.
3. `SwitchMaterial` "Recordar usuario" con `SharedPreferences`.
4. `UserEntity` en Room (tabla `usuarios`, password hasheado SHA-256,
   `pendiente_sincronizacion`) para cumplir "guardado en local SQLite".
5. CRUD de vehículos: **editar y eliminar** en la app (la API ya tiene PUT/DELETE).
6. Estado de sincronización por registro, cola de pendientes real
   (`SyncRepository.pushPendingChanges` hoy es no-op) y reintento en Perfil con contador
   y botón.
7. `lat`/`lng` en `TallerEntity`, modelo `Taller` y seed local.
8. `MapFragment` con `SupportMapFragment`, marcadores de talleres y cámara/zoom.

---

## 4. No alcance

- **No se tocan los controladores** (`controllers/*`). Ni rutas, ni firmas, ni validaciones
  Bean Validation de los endpoints.
- No se borra código JPA: entidades, `repositories/*`, `implementations/*` viejas y
  `DataSeeder` se conservan desactivados.
- No se añade Firebase SDK, `google-services.json` ni Firebase Auth a la app.
- No se implementa el CRUD de las otras 4 entidades (citas, órdenes, servicios, talleres)
  en la app: se mantienen como espejo de lectura.
- No se pide ubicación del usuario (`ACCESS_FINE_LOCATION`): solo se pintan talleres.
- No se añaden DI, Hilt, corrutinas ni Kotlin.
- No se inventan versiones de librerías: se fija la versión estable verificada al
  implementar (ver sección 7.9).

---

## 5. Anti-objetivos

- **No** crear una capa de abstracción de sincronización para 5 entidades. Solo usuarios y
  vehículos sincronizan en el parcial.
- **No** duplicar la cola `pendingQueue` en memoria: el estado pendiente vive en Room, que
  es la fuente de verdad; la cola en RAM es solo el buffer del push.
- **No** escribir en Firestore desde la app. La app escribe en Room y, si hay red, en la API.
- **No** migrar la app a `SQLiteOpenHelper` nativo: Room ya es SQLite y la rúbrica pide el
  manejo de tablas SQLite, que Room cumple.
- **No** borrar los tests viejos ni `DataSeeder` JPA: se desactivan con `@Profile("jpa")`.
- **No** exponer la ruta del JSON ni la API key de Maps en este documento ni en el repo.

---

## 6. Decisiones (tomadas por el usuario; no se cuestionan)

| # | Decisión | Consecuencia en el código |
| :-- | :--- | :--- |
| D1 | Firestore es la única base de datos de la API. Postgres/Neon queda fuera de servicio. | `application.yml` excluye `DataSourceAutoConfiguration`, `HibernateJpaAutoConfiguration` y `JpaRepositoriesAutoConfiguration`. El código JPA sigue compilando con `@Profile("jpa")`. |
| D2 | Firestore se escribe **desde la API**, nunca desde la app. | La app no añade Firebase SDK. Todo el alta/baja de la nube pasa por `POST/PUT/DELETE /api/**`. |
| D3 | Paquete nuevo exacto: `com.ues.dam.integration.firebase`. | Subpaquetes `config`, `repository`, `service` y `seed`. |
| D4 | Imágenes en Cloudinary, Firestore guarda URL + metadatos. | `Adjunto` mantiene `url` y `publicId`; `CloudinaryService` se reutiliza tal cual. |
| D5 | Credencial por cuenta de servicio JSON, ruta en variable de entorno. | `FIREBASE_SERVICE_ACCOUNT_PATH` y `FIREBASE_PROJECT_ID` en `.env` (ya en `.gitignore`). |
| D6 | Sin Firebase Auth; reglas `allow read, write: if false`. | La única entrada es la API. La app no conoce el project id. |
| D7 | Entidad del criterio 3 = **Vehículos** (CRUD en Room + API/Firestore). | `VehiculoRepositoryImpl` pasa a Room + API; `getVehiculos` deja de hacer GET puro a la API y lee Room. |
| D8 | Migración Room: **destructiva**. | `AppDatabase` sube a `version = 4` y conserva `fallbackToDestructiveMigration()`. Justificación: demo académica, los datos se re-descargan de la API en el primer arranque. |
| D9 | Borrado lógico (`PENDING_DELETE`) con `DELETE` físico tras subir a la API. | Sin columna nueva: las consultas filtran `estado_sincronizacion != 'PENDING_DELETE'`. |
| D10 | Autenticación: `AuthenticationManager` + `UserDetailsService` se mantienen, pero el `UserDetailsService` activo es el de Firestore. | `FirestoreUserDetailsService` (`@Profile("!jpa")`) + `CustomUserDetailServices` (`@Profile("jpa")`). El bean `AuthenticationManager` de `SecurityConfig` no cambia. |
| D11 | `Taller` gana `latitud` y `longitud` en la API y en Room. | Permite el mapa sin una tabla nueva. |

---

## 7. Diseño de la integración Firestore en la API

### 7.1 `FirebaseConfig`

Clase `com.ues.dam.integration.firebase.config.FirebaseConfig`, `@Configuration`,
`@Profile("!jpa")`, expone un `@Bean Firestore firestore()`.

Comportamiento:

1. Lee `FIREBASE_SERVICE_ACCOUNT_PATH`. Si está vacío o no existe el archivo, lanza una
   excepción en el arranque con mensaje accionable:
   `No se configuró FIREBASE_SERVICE_ACCOUNT_PATH (o el archivo no existe). Sin Firestore la API no arranca.`
2. Si `FirebaseApp.getApps()` está vacío, inicializa
   `FirebaseOptions.builder().setCredentials(GoogleCredentials.fromStream(...)).setProjectId(...).build()`
   y `FirebaseApp.initializeApp(options)`.
3. Devuelve `FirestoreOptions.getDefaultInstance().getService()` (o construido con el
   `FirebaseApp` de arriba).
4. Guarda el `Firestore` resultante como `@Bean` para que lo inyecten el repositorio, los
   servicios y el seeder.

Fail-fast: si la variable falta, la aplicación **no arranca** con un error claro; no hay
modo degradado.

### 7.2 `FirestoreRepository<T>`

Clase genérica `com.ues.dam.integration.firebase.repository.FirestoreRepository<T>`.
Recibe el `Firestore` por constructor. API:

```
List<T> findAll(String collection)
T findById(String collection, String id)          // null si no existe
T save(String collection, String id, T entity)    // sobrescribe (set)
void delete(String collection, String id)
List<T> findBy(String collection, String field, Object value)   // whereEqualTo
```

Mapeo entidad ↔ `Map<String,Object>`:

- **Entidad → Map:** `objectMapper.convertValue(entity, Map.class)`, luego:
  - se descartan los valores `null`;
  - se descartan los campos anotados con `@JsonIgnore` o `@Transient` (importante: esto
    saca `Usuario.passwordHash` de las respuestas y `OrdenAdjunto.adjunto`, que es `@Transient`);
  - se convierten `LocalDateTime`/`Instant` a **string ISO-8601** con
    `DateTimeFormatter.ISO_LOCAL_DATE_TIME` (evita depender de `JavaTimeModule`, que en
    Spring Boot 4 / Jackson 3 es un artifact distinto);
  - se añade `actualizadoEn` con `FieldValue.serverTimestamp()`.
- **Map → entidad:** se quita `actualizadoEn`, y los campos declarados como
  `LocalDateTime` en la clase se parsean desde ISO-8601 (se detectan por reflexión sobre
  `type.getDeclaredFields()`, así el mapper no depende de módulos de fecha). Después se
  reconstruye con `objectMapper.convertValue(map, type)`.
- Uso de `tools.jackson.databind.ObjectMapper` (Jackson 3 que trae Spring Boot 4), no
  `com.fasterxml.jackson`. El mapper se inyecta de `SecurityConfig`/autoconfiguración.

### 7.3 Las 8 implementaciones en `com.ues.dam.integration.firebase.service`

Todas `@Service @Profile("!jpa")` e implementan la interfaz de `services` sin cambiarla.
Reutilizan la lógica de negocio del código viejo; no la copian entera.

| Nueva clase | Interfaz | Lógica que conserva del código viejo |
| :--- | :--- | :--- |
| `FirestoreAuthServices` | `AuthServices` | `normalizeEmail` (trim + lowercase), BCrypt al registrar, UUID generado en el servidor, rol por defecto `cliente`, conflicto de email → **409**, login vía `AuthenticationManager` → 401 si falla, `me()` → 404 si no existe, `logout` valida el token con `JwtUtil`, `verifyToken` devuelve `{valid:true, email}`. |
| `FirestoreUsuariosServices` | `UsuariosServices` | `getAll(rol)` = `findBy("usuarios","rol",rol)` (o `findAll` si `rol` es nulo/vacío); `getById` → 404 si falta. |
| `FirestoreVehiculosServices` | `VehiculosServices` | CRUD con UUID en el servidor, 404 en update/delete, validación de campos no vacíos. |
| `FirestoreTalleresServices` | `TalleresServices` | CRUD + `latitud`/`longitud`. |
| `FirestoreServiciosServices` | `ServiciosServices` | CRUD, 404 en update/delete. |
| `FirestoreCitasServices` | `CitasServices` | `getAll(estado)` valida contra `ESTADOS_CITA = {PROGRAMADA, CONFIRMADA, CANCELADA, CONVERTIDA}` → 400 si es inválido; `getAll()` sin filtro; `create` sobrescribe el id con UUID; `update`; `delete` → 404; `aprobar`/`rechazar` exigen estado `PROGRAMADA` → **409** si no; `convertir(citaId, datos)` genera `ORD-<año>-<n>`, estado `RECIBIDO`, copia `vehiculoId`/`tallerId`/`fecha` de la cita, valida `total >= 0` y `avance 0..100`, y deja la cita en `CONVERTIDA`. |
| `FirestoreOrdenesServices` | `OrdenesServices` | CRUD + `getByVehiculo` + `getByTecnico` (una sola consulta `findBy`). |
| `FirestoreAdjuntoServices` | `AdjuntoServices` | Subida a Cloudinary (reutiliza `CloudinaryService`), `AdjuntoCategoria` para la carpeta y para saber si requiere `usuarioId`/`vehiculoId`/`ordenId`, límite 5 MB, tipos `image/jpeg|png|webp` y `application/pdf`, máximo 20 adjuntos por orden, 1 foto por vehículo (reemplazo), pivote `orden_adjuntos`, `eliminar` = borrar el documento en Firestore + destruir en Cloudinary, y `resolverUsuarioId` (el principal que deja `JwtFilter` es el email; traducción a id con 401/403). |

Contratos de error que **deben** conservarse (mismos estados y mensajes):
`ApiException` con `HttpStatus` 400 / 401 / 403 / 404 / 409, y el envelope
`ApiResponse{data,message,method}` vía `ResponseWrapperAdvice` + `HandlerResponse`.

### 7.4 `FirestoreUserDetailsService`

`com.ues.dam.integration.firebase.service.FirestoreUserDetailsService implements UserDetailsService`,
`@Service @Profile("!jpa")`.

- `loadUserByUsername(email)`: busca en `usuarios` por email normalizado; construye
  `org.springframework.security.core.userdetails.User` con `passwordHash` y el rol.
- Si no existe: `UsernameNotFoundException("Usuario no encontrado: " + email)`.
- `@Profile("jpa")` pasa a `CustomUserDetailServices` (que usa `UsuarioRepository`).

**Verificación obligatoria:** `SecurityConfig.authenticationManager(AuthenticationConfiguration)`
sigue devolviendo un bean porque Spring Security construye el `DaoAuthenticationProvider`
con el `UserDetailsService` + `PasswordEncoder` (BCrypt) presentes. Sin base de datos.

### 7.5 `FirestoreDataSeeder`

`com.ues.dam.integration.firebase.seed.FirestoreDataSeeder`, `ApplicationRunner`,
`@Profile("!jpa")`.

Idempotente: si la colección `usuarios` **no está vacía**, no hace nada. Si está vacía,
siembra con los mismos ids fijos que el seeder JPA (para que el smoke test sea reproducible):

- 3 usuarios con password `pits360` (BCrypt): `cliente@pits360.com` (rol `cliente`),
  `tecnico@pits360.com` (`tecnico`), `admin@pits360.com` (`admin`).
- 2 talleres con **coordenadas de San Salvador**: `AutoCentro Pits Santa Ana` y
  `Mecanica Rumen Palmar`, con `latitud`/`longitud`.
- 4 servicios (aceite, frenos, diagnóstico, alineación).
- 2 vehículos (`P123-456`, `C987-321`).
- 2 citas (`PROGRAMADA`, `CONFIRMADA`).
- 2 órdenes (`EN_PROCESO`, `FINALIZADO`).

### 7.6 Desactivación de JPA sin borrar

- `@Profile("jpa")` en las **8** implementaciones viejas de `implementations/`.
- `@Profile("jpa")` en `CustomUserDetailServices` y en `DataSeeder`.
- `@Profile("!jpa")` en las **8** nuevas de `integration/firebase/service`, en
  `FirestoreUserDetailsService`, en `FirebaseConfig`, en `FirestoreRepository` y en
  `FirestoreDataSeeder`.
- `application.yml` excluye la autoconfiguración:
  `spring.autoconfigure.exclude` con `DataSourceAutoConfiguration`,
  `HibernateJpaAutoConfiguration` y `JpaRepositoriesAutoConfiguration`.
- `application-jpa.yml` (nuevo): perfil `jpa` con `spring.config.activate.on-profile: jpa`
  y las claves de `datasource`/`jpa` reactivadas, para volver atrás.

> **Riesgo de nombres de clase en Spring Boot 4.1.1:** Spring Boot 4 migró paquetes
> (`org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration` pasó a
> `org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration`, y análogo para
> JPA). El plan exige **verificar los FQCN reales** antes de fijarlos; si la exclusión por
> nombre falla, el criterio de aceptación sigue siendo el mismo: **la API arranca sin
> DataSource**. Alternativa robusta: `@EnableAutoConfiguration(exclude = {...})` en
> `Pits360Application` con los FQCN verificados.

### 7.7 Colecciones Firestore

`usuarios`, `vehiculos`, `talleres`, `servicios`, `citas`, `ordenes`, `adjuntos`,
`orden_adjuntos`.

- **Doc id = `id` (UUID).** Justificación: el `id` ya es la clave de negocio y el
  identificador que usa el cliente; así `getById` es una lectura directa
  (`collection(id).document(id).get()`) en vez de una consulta filtrada, y no hace falta
  un índice extra.
- **Campos** = los de la entidad + `actualizadoEn` (`FieldValue.serverTimestamp()`).
- `orden_adjuntos` guarda `ordenAdjuntoId`, `ordenId`, `adjuntoId`, `descripcion`,
  `visible`, `esPrincipal`. `OrdenAdjunto.adjunto` es `@Transient` y **no** se persiste;
  se reconstruye al leer (join a mano con `findById` de `adjuntos`).

### 7.8 Consultas e índices

Todas las consultas del parcial son de **igualdad sobre un solo campo**, así que no se
necesita ningún índice compuesto (Firestore crea el índice de campo único automáticamente):

| Consulta | Colección | Campo | Índice compuesto |
| :--- | :--- | :--- | :--- |
| `citas?estado` | `citas` | `estado` | no |
| `ordenes?tecnicoId` | `ordenes` | `tecnicoId` | no |
| `ordenes?vehiculoId` | `ordenes` | `vehiculoId` | no |
| `usuarios?rol` | `usuarios` | `rol` | no |
| `adjuntos?vehiculoId` | `adjuntos` | `vehiculoId` | no |

**No se declara ningún índice compuesto.** Si en el futuro se ordenara y se filtrara a la
vez, ahí sí haría falta; no es el caso del parcial.

### 7.9 Variables de entorno y versiones

Nuevas en `.env` de la API (solo nombres, nunca valores en el repo):

```
FIREBASE_SERVICE_ACCOUNT_PATH=/ruta/absoluta/serviceAccountKey.json
FIREBASE_PROJECT_ID=mi-proyecto
```

`.env` ya está en `.gitignore` de la API. El JSON de cuenta de servicio **no** se añade al
repo.

Dependencias nuevas (versión **a fijar, estable y verificada al implementar** en Maven
Central / Google Maven):

- API: `com.google.firebase:firebase-admin`.
- App: `com.google.android.gms:play-services-maps`.

No se inventan números de versión en este documento.

---

## 8. Contratos que no cambian

Interfaces de `com.ues.dam.pits360.services` y controladores: **intactos**. Resumen para
que el implementador no toque nada de esto:

- `AuthServices`: `login`, `register`, `verifyToken`, `logout`, `me`.
- `UsuariosServices`: `getAll(String rol)`, `getById(String)`.
- `VehiculosServices`, `TalleresServices`, `ServiciosServices`: `getAll`, `getById`,
  `create`, `update`, `delete`.
- `CitasServices`: `getAll(String estado)` + `default getAll()`, `getById`, `create`,
  `update`, `delete`, `aprobar`, `rechazar`, `convertir`.
- `OrdenesServices`: `getAll`, `getById`, `create`, `update`, `delete`, `getByVehiculo`,
  `getByTecnico`.
- `AdjuntoServices`: `subir`, `listarPorVehiculo`, `listarPorOrden`, `eliminar`.

Rutas: `/api/auth`, `/api/usuarios`, `/api/vehiculos`, `/api/talleres`, `/api/servicios`,
`/api/citas`, `/api/ordenes`, `/api/adjuntos`. Envelope `ApiResponse{data,message,method}`
vía `ResponseWrapperAdvice` + `HandlerResponse`. Errores vía `ApiException` +
`GlobalExceptionHandler`.

Entidades (`com.ues.dam.pits360.entities`), todas con `@Id String` UUID generado en el
servicio (sin `@GeneratedValue`), Lombok `@Data @Builder`:

- `Usuario`: `id`, `nombre`, `email` (unique), `passwordHash` (`@JsonIgnore`), `rol`.
  Roles: `cliente | tecnico | admin`.
- `Vehiculo`: `id`, `placa`, `marca`, `modelo`, `anio` Integer, `kilometraje` Integer.
- `Taller`: `id`, `nombre`, `direccion`, `telefono`, `rating` Double, **+ `latitud` Double
  y `longitud` Double**.
- `Servicio`: `id`, `nombre`, `descripcion`, `precio` Double, `duracion` Integer.
- `Cita`: `id`, `fecha` String `YYYY-MM-DD`, `hora` String `HH:mm`, `estado` String,
  `vehiculoId`, `tallerId`.
- `Orden`: `id`, `numero`, `estado`, `vehiculoId`, `tallerId`, `fecha`, `total` Double,
  `tecnicoId`, `citaId`, `nota`, `trabajos`, `metodoPago`, `avance` Integer.
- `Adjunto`: `adjuntoId`, `fechaCreacion` LocalDateTime, `url`, `publicId`, `tipoArchivo`,
  `formato`, `tamano` Long, `nombreOriginal`, `vehiculoId`, `ordenId`, `esPrincipal`
  Boolean, `descripcion`.
- `OrdenAdjunto`: `ordenAdjuntoId`, `ordenId`, `adjuntoId`, `descripcion`, `visible`,
  `esPrincipal`, `adjunto` `@Transient`.

Tests actuales: 46, todos Mockito puros (`@ExtendWith(MockitoExtension.class)`), sin
`@SpringBootTest` ni base de datos. Deben seguir pasando **sin cambios**.

---

## 9. Lado Android

### 9.1 Criterio 2 — splash, validaciones, recordar usuario, guardado local

- **Splash 2–3 s:** `SplashFragment` baja el `postDelayed` de `5000` a `2500` ms.
- **`AuthValidator`** (nuevo, sin dependencias): email `Patterns.EMAIL_ADDRESS`,
  password `^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,}$`, nombre `trim().length() >= 7`,
  confirmación de contraseña.
- **`UserEntity`** (nueva, tabla `usuarios`) y su DAO: columnas `email` (PK), `nombre`,
  `password` (SHA-256 hex), `rol`, `pendiente_sincronizacion` (INTEGER default 0).
- **Registro:** valida con `AuthValidator` (hoy: email libre + password mínimo 6), registra
  en la API (`POST /api/auth/register`) y guarda la fila local con SHA-256 y
  `pendiente_sincronizacion = 0`.
- **Login:** valida con `AuthValidator`; `SwitchMaterial` "Recordar usuario" con
  `SharedPreferences` (`pits360_prefs`); al abrir, precarga el email solo si el switch está
  activo.
- **`AppDatabase` sube a `version = 4`** (migración destructiva).

### 9.2 Criterio 3 — CRUD de vehículos en local + API/Firestore

- `VehiculoEntity` gana `estado_sincronizacion` (`SYNCED | PENDING_CREATE | PENDING_UPDATE
  | PENDING_DELETE`) y `actualizado_en`.
- `VehiculoDao`: `observeAll`/`getAll` filtran `PENDING_DELETE`; añade `getPendientes()` y
  `countPendientes()`.
- `Pits360Api`: añade `PUT vehiculos/{id}` y `DELETE vehiculos/{id}` (la API ya los tiene).
- `VehiculoRepository` + `VehiculoRepositoryImpl`: CRUD offline-first. Escribe en Room
  primero; si hay red, llama a la API (que escribe en Firestore). `crear` genera el UUID
  local. `eliminar` es lógico (`PENDING_DELETE`) y físico tras sincronizar.
- `DetalleVehiculoFragment`: botones **Editar** y **Eliminar** (con confirmación).
- `AnadirVehiculoFragment`: guardar con el repo nuevo y aviso de pendiente.
- `VehiculoAdapter` + `item_vehiculo.xml`: pill de estado por fila
  (`Sincronizado` / `Pendiente`).

### 9.3 Criterio 4 — offline y sincronización

- `SyncRepository.pushPendingChanges` deja de ser no-op: recorre `usuarios` con
  `pendiente_sincronizacion = 1` y `vehiculos` con `estado_sincronizacion != 'SYNCED'`,
  los sube a la API, actualiza los estados y publica el contador en `SyncStatus`.
- `SyncStates` (nuevo): constantes `String` `SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`,
  `PENDING_DELETE`.
- Perfil (cliente y técnico): tarjeta con `Pendientes: N` y botón
  "Sincronizar datos pendientes con la nube"; reintento automático en `onResume`.
- `SyncWorker`: además del pull, ejecuta el push de pendientes.

### 9.4 Criterio 5 — mapa

- `TallerEntity` y modelo `Taller`: `latitud`, `longitud`.
- Seed local (`FakeTallerRepository` y el seed de `TallerRepositoryImpl`) con coordenadas de
  San Salvador.
- `ui/cliente/MapFragment.java` + `res/layout/fragment_map.xml` con
  `com.google.android.gms.maps.SupportMapFragment` (`@+id/map`).
- Fuente: `TallerDao.getAll()`. Marcadores con título `nombre` y snippet `direccion`.
- Cámara: `CameraUpdateFactory.newLatLngZoom(primerTaller, 15f)`; sin coordenadas, San
  Salvador (13.6929, -89.2182) zoom 12.
- Accesos: ítem "Mapa" del drawer del cliente y botón "Ver en mapa" en `DetalleTallerFragment`.
- `AndroidManifest.xml`: `meta-data com.google.android.geo.API_KEY` con
  `@string/google_maps_key` (en `secrets.xml`, ignorado por `.gitignore`).
- **Sin** Firebase SDK ni `google-services.json`.

---

## 10. Riesgos

| Riesgo | Impacto | Mitigación |
| :--- | :--- | :--- |
| **Sin la variable `FIREBASE_SERVICE_ACCOUNT_PATH` la API no arranca** | Bloquea toda la demo. | `FirebaseConfig` falla rápido con mensaje accionable; Lote 0 bloqueante y validación de arranque en el Lote 1. |
| **Cuenta de servicio sin el rol adecuado** | El Admin SDK da 403 al leer/escribir. | Crear la cuenta con el rol *Propietario* (o *Editor*) sobre el proyecto, y verificar con un arranque real en el Lote 1. |
| **Latencia extra por escritura remota** | El CRUD se siente más lento que JPA local. | Aceptado: Firestore es la nube del parcial. La app escribe primero en Room (respuesta inmediata) y sincroniza después. |
| **El `lat/lng` cambia `TallerEntity` y requiere migración destructiva** | Se pierde la caché local de talleres en el primer arranque. | Aceptado (D8). Los talleres se re-descargan de la API en el primer arranque. |
| **La app sigue dependiendo de la API levantada para escribir en la nube** | Sin la API, solo funciona el modo offline local. | Es el diseño pedido. La demo exige la API corriendo; se documenta en el guion. |
| **FQCN de las exclusiones de autoconfiguración en Spring Boot 4** | Si el nombre es wrong, la app arranca con DataSource y falla sin la BD. | Verificar los FQCN reales en el Lote 1; criterio de aceptación = arrancar sin DataSource. Alternativa `@EnableAutoConfiguration(exclude=...)`. |
| **`google-services.json` / `secrets.xml` / JSON de cuenta de servicio en el repo** | Fuga de la API key de Maps y de las credenciales. | `.gitignore` los cubre; el repo no es git (`Is directory a git repo: no`), se revisa antes de comprimir la entrega. |
| **`DataIntegrityViolationException` en el manejador global** | Sin JPA no se lanza, pero el handler sigue compilando. | No se toca; no afecta. |

---

## 11. Guía de consola (Lote 0, la ejecuta el usuario)

Bloqueante: sin estos pasos el Lote 1 no compila ni arranca.

1. **Proyecto Firebase.** <https://console.firebase.google.com> → *Agregar proyecto* →
   `pits360-parcial` → desactivar Google Analytics.
2. **Firestore.** *Compilación → Firestore Database* → *Crear base de datos* → modo
   **Producción** → ubicación `us-central1` (o la más cercana). Copiar el **project id**.
3. **Reglas de Firestore.** Pegar `rules_version = '2'; service cloud.firestore { match
   /databases/{database}/documents { match /{document=**} { allow read, write: if false; } } }`
   y publicar. El Admin SDK las ignora; la app no puede entrar.
4. **Cuenta de servicio.** *Configuración del proyecto → Cuentas de servicio → Generar nueva
   clave privada* → descargar el JSON. Guardarlo fuera del repo.
5. **Permisos.** El rol de la cuenta de servicio debe permitir Firestore (p. ej. *Propietario*
   o *Editor*).
6. **`.env` de la API.** Añadir `FIREBASE_SERVICE_ACCOUNT_PATH=/ruta/absoluta/....json` y
   `FIREBASE_PROJECT_ID=<project id>`.
7. **Maps SDK for Android.** <https://console.cloud.google.com> (mismo proyecto) → *APIs y
   servicios → Biblioteca* → habilitar **Maps SDK for Android**.
8. **API key de Maps.** *Credenciales → Crear credenciales → Clave de API* → restringir:
   *Apps para Android* → `com.dramos.pits360` + el **SHA-1 debug** (con
   `.\gradlew.bat signingReport`) → *Restricciones de API* → solo **Maps SDK for Android**.
9. **`secrets.xml`.** Crear `app/src/main/res/values/secrets.xml` con
   `<string name="google_maps_key" translatable="false">API_KEY_DEL_PASO_8</string>` y
   añadir el archivo a `.gitignore`.
10. **`.gitignore`.** Añadir `app/src/main/res/values/secrets.xml`. Verificar que
    `DAM235-PROYECTO-API/.env` ya lo está.

---

## 12. Evidencia para la rúbrica

- Consola Firestore: colecciones `usuarios`, `vehiculos`, `talleres`, `servicios`, `citas`,
  `ordenes` con documentos visibles y `actualizadoEn` de servidor.
- App: splash (2.5 s), login con validaciones, registro, garaje con CRUD y pill de estado,
  perfil con contador de pendientes y botón de sincronizar, mapa con marcadores.
- Offline: modo avión → crear/editar/eliminar → contador sube → quitar modo avión →
  *Sincronizar* → contador a 0 → documentos actualizados en consola.
- API: `GET /api/talleres` devuelve `latitud`/`longitud`; `mvn test` en verde con los 46
  tests sin tocar.
