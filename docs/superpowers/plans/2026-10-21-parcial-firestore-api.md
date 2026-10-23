# Parcial Firestore vía API — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Cumplir al 100% los 5 criterios del parcial (splash, login/registro con validaciones y guardado local, CRUD de vehículos local+nube, sincronización offline, mapa) sin romper el proyecto Pits360.

**Architecture:** La app Android conserva Room + Retrofit y no incluye ningún SDK de Firebase. La API Spring Boot sustituye Postgres por Firestore mediante un paquete nuevo `com.ues.dam.integration.firebase` con el Admin SDK; el código JPA viejo se apaga con `@Profile("jpa")` y no se borra.

**Tech Stack:** Android Java (AGP 9.2.1, minSdk 24, compileSdk 36.1, Room 2.6.1, Retrofit 2.9, WorkManager 2.9, Navigation 2.7.7) · API Spring Boot 4.1.1 / Java 21 · Firebase Admin SDK (Firestore) · Cloudinary · Google Maps SDK for Android · JWT + BCrypt.

**Spec:** `docs/plans/20-10-2026-spec-parcial-firebase.md`

## Estado (actualizar al cerrar cada tarea)

- Hecho: Tasks 1–22, verificadas en emulador `Pixel_10_Pro_XL` (Android 17).
- API: 95 tests verdes. App: `assembleDebug` verde, 10 tests unitarios.
- Prueba real en emulador: splash → login con validaciones → registro → Home; CRUD de vehículo con Firestore; modo avión → `Pendientes: 1` → sincronizar → `Pendientes: 0` y documento en Firestore; mapa con 2 marcadores en San Salvador; "Recordar usuario" persiste tras cerrar la app.
- Correcciones del reviewer aplicadas: log HTTP a `BASIC`, perfil solo exige contraseña actual al cambiarla, `PENDING_CREATE` se conserva al editar, callback tras insertar en Room, `exclude: []` en el perfil `jpa`, marcadores sin coordenadas descartados.
- Corrección extra detectada en la prueba: `GarajeFragment` no refrescaba al volver del formulario; ahora recarga en `onResume`.
- Pendiente: grabar el video.

## Global Constraints

- Paquete nuevo de la API: `com.ues.dam.integration.firebase` (ruta `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/`).
- Firestore es la única base de la API. Postgres/Neon queda fuera de servicio.
- El código JPA viejo NO se borra: se desactiva con `@Profile("jpa")`.
- Los controllers existentes (`com.ues.dam.pits360.controllers`) NO se modifican. Cualquier endpoint nuevo vive en el paquete `integration`.
- Imágenes: siguen en Cloudinary. Firestore guarda solo URL y metadatos.
- La app Android NO incluye `firebase-firestore`, ni el plugin `google-services`, ni `google-services.json`.
- Reglas de Firestore: `allow read, write: if false`. El Admin SDK las ignora.
- Envelope de respuesta: `ApiResponse{data, message, method}`. Base path `/api`. Puerto 8080.
- JWT HS256, expiración 1800000 ms. Password con BCrypt.
- IDs: `String` UUID generados en el servicio, nunca por Firestore.
- API: Java 21. App: Java 11, minSdk 24, targetSdk 36, compileSdk 36.1.
- `MAPS_API_KEY` se lee de `local.properties` de la app y se inyecta con `manifestPlaceholders`.
- Sin pasos de `git commit`: el usuario es el único que commitea.

## Review Focus

| # | Modo de fallo | Tarea que lo cubre |
| :-- | :--- | :--- |
| 1 | `getById` de un documento inexistente devuelve `null` y la API responde 200 con `data:null` en vez de 404 | Tasks 3–9 (cada una con assert de 404) |
| 2 | Un campo `null` rompe `document.set()` o deja documentos con huecos | Task 2 (mapeo omite nulos) |
| 3 | `LocalDateTime` serializado como objeto y Firestore lo rechaza | Task 2 (ISO-8601 + round-trip) |
| 4 | La API arranca sin cuenta de servicio y falla con un error críptico | Task 1 (fail-fast con mensaje accionable) |
| 5 | Registro concurrente con el mismo email crea dos usuarios | Task 8 (consulta previa + conflicto 409; límite documentado) |

---

## Task 1: Dependencia y arranque de Firebase

**Files:**
- Modify: `DAM235-PROYECTO-API/pom.xml`
- Create: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/config/FirebaseConfig.java`
- Create: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/config/FirestoreCollections.java`

**Interfaces:**
- Consumes: nada.
- Produces: `@Bean Firestore firestore()`; constantes `USUARIOS`, `VEHICULOS`, `TALLERES`, `SERVICIOS`, `CITAS`, `ORDENES`, `ADJUNTOS`, `ORDEN_ADJUNTOS`.

- [ ] **Step 1: Añadir `com.google.firebase:firebase-admin` a `pom.xml`** con la última versión estable publicada en Maven Central (verificarla en el momento, no inventarla).
- [ ] **Step 2: Escribir `FirestoreCollections`** con las 8 constantes `public static final String` y constructor privado.
- [ ] **Step 3: Escribir `FirebaseConfig`** (`@Configuration`, `@Profile("!jpa")`): lee `FIREBASE_SERVICE_ACCOUNT_PATH`; si falta o el archivo no existe lanza `IllegalStateException("Falta FIREBASE_SERVICE_ACCOUNT_PATH...")`; inicializa `FirebaseApp` solo si `FirebaseApp.getApps().isEmpty()`; expone `@Bean Firestore`.
- [ ] **Step 4: Compilar.** Run: `.\mvnw.cmd compile` (desde `DAM235-PROYECTO-API`). Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Verificar el fail-fast.** Run con la variable sin definir. Expected: la app no arranca y el mensaje nombra `FIREBASE_SERVICE_ACCOUNT_PATH`.

## Task 2: Repositorio genérico y mapeo de documentos

**Files:**
- Create: `.../integration/firebase/repository/FirestoreRepository.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreMappingTest.java`

**Interfaces:**
- Consumes: `Firestore`, `FirestoreCollections`.
- Produces:
  - `FirestoreRepository<T>(Firestore db, String collection, Class<T> type, Function<T,String> idOf, BiConsumer<T,String> idSetter)`
  - `List<T> findAll()`, `Optional<T> findById(String id)`, `T save(T entity)`, `void delete(String id)`, `List<T> findBy(String field, Object value)`

- [ ] **Step 1: Test primero.** Cuatro asserts: un `Adjunto` con `fechaCreacion` no nulo produce un `Map` con `fechaCreacion` de tipo `String` ISO-8601; un campo nulo no aparece en el `Map`; `adjunto` (`@Transient`) no aparece; el round-trip `Map → Adjunto` devuelve el mismo `LocalDateTime`.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreMappingTest`. Expected: FAIL, clase no existe.
- [ ] **Step 3: Implementar.** Mapeo con `tools.jackson.databind.ObjectMapper` (Jackson 3), `convertValue` a `Map`, eliminar entradas nulas, eliminar campos anotados `@Transient` por reflexión, convertir `LocalDateTime` a `String` ISO y de vuelta al leer. `save` añade `actualizadoEn` con `FieldValue.serverTimestamp()`.
- [ ] **Step 4: Correr y ver pasar.** Run: `.\mvnw.cmd test -Dtest=FirestoreMappingTest`. Expected: PASS, 4 tests.

## Task 3: Vehículos en Firestore

**Files:**
- Create: `.../integration/firebase/service/FirestoreVehiculosServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreVehiculosServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>` (Task 2).
- Produces: clase que implementa `com.ues.dam.pits360.services.VehiculosServices` (`getAll`, `getById`, `create`, `update`, `delete`).

- [ ] **Step 1: Test.** `create` sin id genera UUID no nulo; `update`/`delete`/`getById` de un id inexistente lanzan `ApiException` con `NOT_FOUND`.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreVehiculosServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** con `@Service @Profile("!jpa")` y `FirestoreRepository<Vehiculo>` sobre `VEHICULOS`.
- [ ] **Step 4: Correr y ver pasar.** Run: `.\mvnw.cmd test -Dtest=FirestoreVehiculosServicesTest`. Expected: PASS.

## Task 4: Servicios en Firestore

**Files:**
- Create: `.../integration/firebase/service/FirestoreServiciosServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreServiciosServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>`.
- Produces: implementación de `ServiciosServices`.

- [ ] **Step 1: Test.** CRUD básico + 404 en `getById`.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreServiciosServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** `@Service @Profile("!jpa")` sobre `SERVICIOS`.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 5: Citas y conversión a orden

**Files:**
- Create: `.../integration/firebase/service/FirestoreCitasServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreCitasServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>`.
- Produces: implementación de `CitasServices`: `getAll(String estado)`, `getById`, `create`, `update`, `delete`, `aprobar`, `rechazar`, `convertir`.

- [ ] **Step 1: Test.** `aprobar` sobre cita no `PROGRAMADA` lanza 409; `convertir` genera `numero` con formato `ORD-<año>-<n>`, estado `RECIBIDA` y deja la cita en `CONVERTIDA`; `getAll("PENDIENTE")` filtra.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreCitasServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** sobre `CITAS` y `ORDENES`, reutilizando el patrón de `implementations/CitasServicesImpl.java` sin copiar código JPA.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS, 3 tests.

## Task 6: Órdenes y filtros

**Files:**
- Create: `.../integration/firebase/service/FirestoreOrdenesServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreOrdenesServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>.findBy`.
- Produces: implementación de `OrdenesServices` con `getByVehiculo` y `getByTecnico`.

- [ ] **Step 1: Test.** `getByTecnico` devuelve solo las órdenes del técnico; `delete` inexistente lanza 404.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreOrdenesServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** sobre `ORDENES` con `findBy("tecnicoId", id)` y `findBy("vehiculoId", id)`.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 7: Adjuntos con Cloudinary

**Files:**
- Create: `.../integration/firebase/service/FirestoreAdjuntoServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreAdjuntoServicesTest.java`

**Interfaces:**
- Consumes: `CloudinaryService`, `AdjuntoCategoria`, `FirestoreRepository<T>`.
- Produces: implementación de `AdjuntoServices` (`subir`, `listarPorVehiculo`, `listarPorOrden`, `eliminar`).

- [ ] **Step 1: Test.** `subir` guarda metadatos y devuelve `url`; `eliminar` borra el documento y llama a Cloudinary; `listarPorVehiculo` filtra.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreAdjuntoServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** sobre `ADJUNTOS` + `ORDEN_ADJUNTOS`. Conservar límites de `implementations/AdjuntoServicesImpl.java` (5 MB, tipos permitidos, 20 por orden, 1 principal por vehículo).
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 8: Auth y usuarios en Firestore

**Files:**
- Create: `.../integration/firebase/service/FirestoreUserDetailsService.java`
- Create: `.../integration/firebase/service/FirestoreAuthServices.java`
- Create: `.../integration/firebase/service/FirestoreUsuariosServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreAuthServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<Usuario>`, `JwtUtil`, `PasswordEncoder`, `AuthenticationManager`.
- Produces: `UserDetailsService`; implementaciones de `AuthServices` y `UsuariosServices`.

- [ ] **Step 1: Test.** Registro con email existente lanza 409; login con password incorrecta lanza 401; `me` de email inexistente lanza 404; registro correcto devuelve token no vacío y `rol = "cliente"`.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreAuthServicesTest`. Expected: FAIL.
- [ ] **Step 3: Implementar.** `FirestoreUserDetailsService.loadUserByUsername` busca por `email` y construye `User.withUsername(email).password(passwordHash).roles(rol.toUpperCase())`. `FirestoreAuthServices` replica el flujo de `implementations/AuthServicesImpl.java` (`AuthenticationManager`, BCrypt en register, JWT, normalización de email).
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS, 4 tests.

## Task 9: Talleres con coordenadas

**Files:**
- Modify: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/pits360/entities/Taller.java`
- Create: `.../integration/firebase/service/FirestoreTalleresServices.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreTalleresServicesTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>`.
- Produces: implementación de `TalleresServices`; `Taller.getLatitud()/getLongitud()` (`Double`).

- [ ] **Step 1: Test.** `create` persiste `latitud`/`longitud` y `getById` las devuelve.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreTalleresServicesTest`. Expected: FAIL (no existen los campos).
- [ ] **Step 3: Añadir los 2 campos** a `Taller` con `@PositiveOrZero` opcional y crear el servicio sobre `TALLERES`.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 10: Seeder idempotente

**Files:**
- Create: `.../integration/firebase/seed/FirestoreDataSeeder.java`
- Test: `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreSeederTest.java`

**Interfaces:**
- Consumes: `FirestoreRepository<T>` de cada colección, `PasswordEncoder`.
- Produces: `@Component @Profile("!jpa") ApplicationRunner`.

- [ ] **Step 1: Test.** Primera ejecución siembra 3 usuarios; segunda ejecución no duplica.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\mvnw.cmd test -Dtest=FirestoreSeederTest`. Expected: FAIL.
- [ ] **Step 3: Implementar** el seed: 3 usuarios (`cliente@`, `tecnico@`, `admin@pits360.com`, password `pits360`), 2 talleres con coordenadas de San Salvador, 4 servicios, 2 vehículos, 2 citas, 2 órdenes. Solo si `USUARIOS` está vacío.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 11: Apagar JPA sin borrar

**Files:**
- Modify: `.../pits360/implementations/{Auth,Usuarios,Vehiculos,Talleres,Servicios,Citas,Ordenes,Adjunto}ServicesImpl.java`
- Modify: `.../pits360/services/CustomUserDetailServices.java`
- Modify: `.../pits360/configs/DataSeeder.java`
- Modify: `DAM235-PROYECTO-API/src/main/resources/application.yml`
- Create: `DAM235-PROYECTO-API/src/main/resources/application-jpa.yml`

**Interfaces:**
- Consumes: nada.
- Produces: perfil `jpa` que reactiva el stack anterior completo.

- [ ] **Step 1: Añadir `@Profile("jpa")`** a las 10 clases viejas.
- [ ] **Step 2: Excluir autoconfiguración** en `application.yml`: `DataSourceAutoConfiguration`, `HibernateJpaAutoConfiguration`, `JpaRepositoriesAutoConfiguration`. Verificar el FQCN exacto en Spring Boot 4.1.1 antes de escribirlo.
- [ ] **Step 3: Crear `application-jpa.yml`** con datasource, `ddl-auto: update` y la lista de exclusiones vacía.
- [ ] **Step 4: Arrancar sin DataSource.** Run: `.\mvnw.cmd spring-boot:run`. Expected: arranca sin intentar conectar a Postgres.
- [ ] **Step 5: Arrancar con perfil jpa.** Run: `.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=jpa`. Expected: arranca y usa Postgres (requiere Neon accesible).

## Task 12: Cierre de la API

**Files:** ninguno.
**Interfaces:** Consumes todo lo anterior. Produces: API estable para el cliente Android.

- [ ] **Step 1: Suite completa.** Run: `.\mvnw.cmd test`. Expected: `BUILD SUCCESSFUL`, los 46 tests viejos verdes y los nuevos también.
- [ ] **Step 2: Smoke real.** Con la cuenta de servicio configurada: `POST /api/auth/login` con `cliente@pits360.com`/`pits360` → 200 con token; `GET /api/talleres` → 2 talleres con `latitud` y `longitud`; `POST /api/vehiculos` → 201 y documento visible en la consola de Firestore.

## Task 13: Validador de autenticación (Android)

**Files:**
- Create: `DAM235-PROYECTO/app/src/main/java/com/dramos/pits360/data/AuthValidator.java`
- Test: `DAM235-PROYECTO/app/src/test/java/com/dramos/pits360/data/AuthValidatorTest.java`

**Interfaces:**
- Consumes: `Patterns.EMAIL_ADDRESS`.
- Produces: `String validarEmail(String)`, `String validarPassword(String)`, `String validarNombre(String)`, `String validarConfirmacion(String, String)`; cada uno devuelve `null` si es válido o el mensaje de error.

- [ ] **Step 1: Test.** Cinco casos inválidos: email sin arroba, password de 7, password sin dígito, nombre de 6, confirmación distinta. Un caso válido devuelve `null` en los cuatro métodos.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\gradlew.bat test --tests "*AuthValidatorTest"`. Expected: FAIL.
- [ ] **Step 3: Implementar** con la regex `^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,}$` y `trim().length() >= 7`.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 14: Login con validaciones y recordar usuario

**Files:**
- Modify: `app/src/main/res/layout/fragment_login.xml`
- Modify: `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java`

**Interfaces:**
- Consumes: `AuthValidator`, `TokenStore` (prefs `pits360_prefs`).
- Produces: `switch_recordar` en el layout; email persistido en la clave `remembered_email`.

- [ ] **Step 1: Añadir `SwitchMaterial`** con id `switch_recordar` y texto "Recordar usuario", usando el estilo de los formularios existentes.
- [ ] **Step 2: Implementar en `LoginFragment`**: validar email y password con `AuthValidator`; al abrir, precargar el email guardado y marcar el switch; al pulsar "Iniciar sesión", guardar el email si el switch está activo y borrarlo si no.
- [ ] **Step 3: Compilar.** Run: `.\gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 4: Comprobar en emulador.** Email inválido y password de 6 muestran error; con el switch activo, cerrar y reabrir la app precarga el email.

## Task 15: Tabla local de usuarios

**Files:**
- Create: `app/src/main/java/com/dramos/pits360/data/entity/UserEntity.java`
- Create: `app/src/main/java/com/dramos/pits360/data/dao/UsuarioDao.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/db/AppDatabase.java`

**Interfaces:**
- Consumes: Room.
- Produces: `@Entity(tableName = "usuarios")` con `email` (PK), `nombre`, `password`, `rol`, `pendiente_sincronizacion`; `UsuarioDao` con `insert`, `upsert`, `getByEmail`, `getPendientes`, `countPendientes`, `markSynced`.

- [ ] **Step 1: Crear `UserEntity`** con las 5 columnas y `@ColumnInfo(name = "nombre_completo")` para `nombre`.
- [ ] **Step 2: Crear `UsuarioDao`** con `@Insert(onConflict = REPLACE)` y `@Query`.
- [ ] **Step 3: Subir `AppDatabase` a `version = 4`** y registrar entidad y DAO.
- [ ] **Step 4: Compilar y arrancar.** Run: `.\gradlew.bat assembleDebug`; instalar y abrir. Expected: sin crash; el log no muestra error de esquema.

## Task 16: Registro con validaciones y guardado local

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/ui/auth/RegistroFragment.java`

**Interfaces:**
- Consumes: `AuthValidator`, `UsuarioDao` (Task 15), `AuthRepository`.
- Produces: fila local en `usuarios` con `pendiente_sincronizacion = 0` tras registro correcto.

- [ ] **Step 1: Sustituir las validaciones locales** por `AuthValidator` en los 4 campos.
- [ ] **Step 2: Tras el registro exitoso**, guardar `UserEntity` con SHA-256 de la password.
- [ ] **Step 3: Compilar.** Run: `.\gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 4: Comprobar.** Nombre de 6 caracteres → "al menos 7 caracteres"; password `abcdefg` → error alfanumérico; registro correcto → fila visible en la base local.

## Task 17: Splash a 2,5 s

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/ui/auth/SplashFragment.java`

**Interfaces:** Consumes nada. Produces: `postDelayed` de `2500`.

- [ ] **Step 1: Cambiar `5000` por `2500`** en el `postDelayed` de navegación.
- [ ] **Step 2: Compilar.** Run: `.\gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3: Comprobar.** Abrir la app y cronometrar: el login aparece entre 2 y 3 segundos.

## Task 18: Estados de sincronización en vehículos (Room)

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/data/entity/VehiculoEntity.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/dao/VehiculoDao.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/db/AppDatabase.java`
- Test: `app/src/test/java/com/dramos/pits360/data/VehiculoDaoTest.java`

**Interfaces:**
- Consumes: Room.
- Produces: constantes `SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE`; columnas `estado_sincronizacion` y `actualizado_en`; `countPendientes()`.

- [ ] **Step 1: Test con Room in-memory.** Un vehículo `PENDING_DELETE` no aparece en `getAll()`; `countPendientes()` cuenta los `!= SYNCED`.
- [ ] **Step 2: Correr y ver fallar.** Run: `.\gradlew.bat test --tests "*VehiculoDaoTest"`. Expected: FAIL.
- [ ] **Step 3: Añadir columnas y queries**; subir `AppDatabase` a `version = 5`.
- [ ] **Step 4: Correr y ver pasar.** Expected: PASS.

## Task 19: CRUD offline-first de vehículos

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/data/api/Pits360Api.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/VehiculoRepository.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/VehiculoRepositoryImpl.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/sync/SyncRepository.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/sync/SyncWorker.java`

**Interfaces:**
- Consumes: `VehiculoDao`, `Pits360Api`.
- Produces: `actualizar(Vehiculo, Callback<Vehiculo>)`, `eliminar(String, Callback<Void>)`, `contarPendientes()`, `subirPendientes(Callback<Integer>)`; `PUT vehiculos/{id}` y `DELETE vehiculos/{id}` en `Pits360Api`.

- [ ] **Step 1: Añadir a `Pits360Api`** `@PUT("vehiculos/{id}")` y `@DELETE("vehiculos/{id}")`.
- [ ] **Step 2: Implementar el repositorio**: escribir siempre en Room con estado pendiente; si hay red, llamar a la API y marcar `SYNCED`; si falla, dejar pendiente y avisar.
- [ ] **Step 3: Implementar `pushPendingChanges`**: recorrer pendientes, llamar a POST/PUT/DELETE y marcar `SYNCED` o borrar la fila tras `PENDING_DELETE`.
- [ ] **Step 4: `SyncWorker`** llama a `pushPendingChanges` antes del pull.
- [ ] **Step 5: Compilar.** Run: `.\gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 6: Comprobar sin red.** Modo avión: crear → `PENDING_CREATE`; editar → `PENDING_UPDATE`; eliminar → desaparece de la lista.

## Task 20: UI de vehículos con editar y eliminar

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/ui/cliente/DetalleVehiculoFragment.java`
- Modify: `app/src/main/res/layout/fragment_detalle_vehiculo.xml`
- Modify: `app/src/main/java/com/dramos/pits360/ui/cliente/adapter/VehiculoAdapter.java`
- Modify: `app/src/main/res/layout/item_vehiculo.xml`

**Interfaces:**
- Consumes: `actualizar`, `eliminar` (Task 19).
- Produces: botones `btn_editar` y `btn_eliminar`; pill de estado por fila.

- [ ] **Step 1: Añadir botones** Editar y Eliminar con el estilo del design system; Eliminar abre diálogo de confirmación.
- [ ] **Step 2: Conectar el formulario de edición** (marca, modelo, año, kilometraje) con `actualizar`.
- [ ] **Step 3: Pill de estado** en `item_vehiculo.xml`: "Sincronizado" o "Pendiente".
- [ ] **Step 4: Compilar y comprobar.** Editar kilometraje se refleja en la ficha; eliminar quita el vehículo de Garaje.

## Task 21: Perfil con sincronización y edición

**Files:**
- Create: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/service/PerfilServices.java`
- Create: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/controller/PerfilController.java`
- Create: `.../integration/firebase/service/FirestorePerfilServices.java`
- Modify: `app/src/main/res/layout/fragment_perfil_cliente.xml`
- Modify: `app/src/main/java/com/dramos/pits360/ui/cliente/PerfilClienteFragment.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/api/Pits360Api.java`

**Interfaces:**
- Consumes: `FirestoreRepository<Usuario>`, `PasswordEncoder`, `AuthValidator`.
- Produces: `PUT /api/perfil` con body `{nombre, passwordActual, passwordNueva}`; en la app, `Call<ApiResponse<User>> actualizarPerfil(@Body PerfilRequest)`.

- [ ] **Step 1: Endpoint nuevo (no modifica controllers existentes).** `PerfilController` en el paquete `integration`, con validación de `passwordActual` y actualización de `nombre`/`passwordHash` en Firestore.
- [ ] **Step 2: Tarjeta "Sincronización"** en el layout de perfil: contador de pendientes y botón "Sincronizar datos pendientes con la nube".
- [ ] **Step 3: `PerfilClienteFragment`**: leer `countPendientes()`, botón que llama a `subirPendientes`, reintento en `onResume`, y formulario de nombre/password con confirmación validado con `AuthValidator`.
- [ ] **Step 4: Compilar API y app.** Run: `.\mvnw.cmd test` y `.\gradlew.bat assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Comprobar.** Con 2 pendientes el contador sube; al pulsar Sincronizar baja a 0; nombre de 6 caracteres muestra error.

## Task 22: Mapa de talleres

**Files:**
- Modify: `DAM235-PROYECTO/app/src/main/java/com/dramos/pits360/data/entity/TallerEntity.java`
- Modify: `app/src/main/java/com/dramos/pits360/model/Taller.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/db/AppDatabase.java`
- Modify: `app/src/main/java/com/dramos/pits360/data/fake/FakeTallerRepository.java`
- Create: `app/src/main/res/layout/fragment_map.xml`
- Create: `app/src/main/java/com/dramos/pits360/ui/cliente/MapFragment.java`
- Modify: `app/src/main/res/navigation/nav_graph.xml`
- Modify: `app/src/main/res/menu/drawer_cliente.xml`
- Modify: `app/src/main/java/com/dramos/pits360/ui/cliente/DetalleTallerFragment.java`
- Modify: `app/src/main/java/com/dramos/pits360/MainActivity.java`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Consumes: `TallerDao`, `MAPS_API_KEY`.
- Produces: `MapFragment` con `SupportMapFragment`; argumento opcional `tallerId`.

- [ ] **Step 1: Dependencia** `com.google.android.gms:play-services-maps` y `manifestPlaceholders["mapsApiKey"] = localProperties.getProperty("MAPS_API_KEY")` en `build.gradle.kts`; `meta-data com.google.android.geo.API_KEY` en el manifest.
- [ ] **Step 2: `lat/lng`** en `TallerEntity` y modelo; `AppDatabase` a `version = 6`; seed local con coordenadas de San Salvador.
- [ ] **Step 3: `fragment_map.xml`** con `SupportMapFragment` id `map`.
- [ ] **Step 4: `MapFragment`** lee talleres de Room, pinta marcadores con título y centra la cámara con zoom 15 sobre el primer taller (o `tallerId` si viene).
- [ ] **Step 5: Navegación**: destino en `nav_graph`, ítem en `drawer_cliente`, `roleOfDestination` y `tabOfDestination` en `MainActivity`, y `btnMapas` de `DetalleTallerFragment`.
- [ ] **Step 6: Compilar y comprobar.** El mapa renderiza (sin recuadro de "API key missing") y muestra al menos un marcador con nombre.

## Task 23: Verificación integral

**Files:** ninguno.
**Interfaces:** Consumes todo. Produces: evidencia para la rúbrica.

- [ ] **Step 1: API.** Run: `.\mvnw.cmd test` desde `DAM235-PROYECTO-API`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 2: App.** Run: `.\gradlew.bat assembleDebug` y `.\gradlew.bat test` desde `DAM235-PROYECTO`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3: Recorrido manual de los 5 criterios** en emulador: splash 2,5 s; validaciones + switch + registro; CRUD de vehículo; modo avión → pendientes → sincronizar; mapa con marcador.
- [ ] **Step 4: Evidencia.** Capturas de la consola de Firestore con `usuarios` y `vehiculos`, y del contador de pendientes antes y después.

## Task 24: Revisión final y demo

**Files:**
- Modify: `docs/plans/20-10-2026-guion-y-matriz-parcial-firebase.md`

**Interfaces:** Consumes el diff completo. Produces: veredicto del reviewer y guion definitivo.

- [ ] **Step 1: Reviewer** sobre el diff completo contra el spec. Expected: `APROBADO` o lista de cambios con `archivo:línea`.
- [ ] **Step 2: Corregir hallazgos** y repetir hasta aprobación.
- [ ] **Step 3: Actualizar el guion** con las pantallas reales y los tiempos medidos.
- [ ] **Step 4: Grabar el video** de máximo 5 minutos siguiendo el guion.

---

## Self-Review

- Cobertura parcial: criterio 1 → Task 17; criterio 2 → Tasks 13–16 y 21; criterio 3 → Tasks 3, 18–20; criterio 4 → Tasks 18–19 y 21; criterio 5 → Task 22.
- Cobertura rúbrica del proyecto: UI 20% → Tasks 14, 20, 22 (estilo existente); Funcionalidad 40% → Tasks 3–10 y 13–21; WS 25% → Tasks 1–12 (API real sobre Firestore); Seguridad 10% → JWT/BCrypt intactos + reglas `if false`; Despliegue 5% → Task 23 en dispositivo/emulador.
- Consistencia de tipos: `FirestoreRepository<T>` es la única puerta a Firestore; todos los servicios nuevos implementan las interfaces existentes de `com.ues.dam.pits360.services`, así que los controllers no cambian de firma.
- Huecos conocidos: el despliegue en IaaS y la publicación en Play Store no están en este plan (son de la entrega final del proyecto, no del parcial). La actualización de perfil exige un endpoint nuevo porque `UsuariosControllers` solo expone GET; vive en `integration` para no tocar controllers.
- Proportion: el plan ocupa ~330 líneas frente a ~290 del spec; no transcribe cuerpos de código.
