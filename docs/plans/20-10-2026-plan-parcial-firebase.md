# Plan — Parcial Pits360: Firestore vía API Spring + Android (Room + Retrofit)

- **Fecha:** 20-10-2026
- **Spec:** `docs/plans/20-10-2026-spec-parcial-firebase.md`
- **Guion y matriz:** `docs/plans/20-10-2026-guion-y-matriz-parcial-firebase.md`
- **Regla de tamaño:** cada ítem toca ≤ 1 archivo, o ≤ 150 líneas de cambio (si toca 2
  archivos pequeños, se justifica por el total de líneas).
- **Estado inicial:** todos los ítems en `PENDIENTE`. El orquestador marca `HECHO`.
- **Agentes usados (7 de 10):** `backend-coder`, `mobile-coder`, `ui-designer`, `patcher`,
  `test-writer`, `validator`, `reviewer`.
- **Prohibido en todo el plan:** tocar `controllers/*`, borrar código JPA, escribir código
  de producción desde este documento, inventar versiones de librerías, exponer secretos.

Rutas base (verificadas):

- API: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/`
- Paquete nuevo API: `DAM235-PROYECTO-API/src/main/java/com/ues/dam/integration/firebase/`
- App: `DAM235-PROYECTO/app/src/main/java/com/dramos/pits360/`

---

## Lote 0 — Credenciales y consola (BLOQUEANTE, lo ejecuta el usuario)

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 0.1 | Crear proyecto Firebase `pits360-parcial`, crear Firestore en modo **Producción** y publicar reglas `allow read, write: if false` | usuario | consola web | — | La consola muestra Firestore creado y las reglas publicadas con `if false` | PENDIENTE |
| 0.2 | Generar la cuenta de servicio (clave privada JSON), guardarla **fuera** del repo y darle rol que permita Firestore | usuario | consola web | 0.1 | El JSON existe en una ruta fuera del repo y la cuenta tiene rol con acceso a Firestore | PENDIENTE |
| 0.3 | Añadir a `.env` de la API `FIREBASE_SERVICE_ACCOUNT_PATH` y `FIREBASE_PROJECT_ID` (solo nombres, sin valores en el repo) | usuario | `DAM235-PROYECTO-API/.env` | 0.1, 0.2 | `.env` tiene las 2 claves; `.env` sigue en `.gitignore` | PENDIENTE |
| 0.4 | Habilitar **Maps SDK for Android**, crear la API key de Maps, restringirla a `com.dramos.pits360` + SHA-1 debug (de `.\gradlew.bat signingReport`) | usuario | consola web | 0.1 | La consola muestra Maps SDK *Habilitada* y la key con las 2 restricciones | PENDIENTE |
| 0.5 | Crear `secrets.xml` con `google_maps_key` y añadirlo a `.gitignore` | patcher | `app/src/main/res/values/secrets.xml`, `.gitignore` | 0.4 | El archivo existe con el string `google_maps_key` y `.gitignore` lo ignora | PENDIENTE |

---

## Lote 1 — Integración Firestore en la API (fundaciones + 5 servicios)

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 1.1 | Añadir la dependencia `com.google.firebase:firebase-admin` (fijar versión estable verificada al implementar) | backend-coder | `DAM235-PROYECTO-API/pom.xml` | 0.3 | `mvnw.cmd compile` descarga la dependencia y compila | PENDIENTE |
| 1.2 | `FirebaseConfig` (`@Configuration @Profile("!jpa")`): lee `FIREBASE_SERVICE_ACCOUNT_PATH`, fail-fast con mensaje claro, expone `@Bean Firestore` | backend-coder | `.../integration/firebase/config/FirebaseConfig.java` | 1.1 | Sin la variable, el arranque falla con el mensaje accionable del spec §7.1; con la variable, el bean `Firestore` existe | PENDIENTE |
| 1.3 | `FirestoreRepository<T>` genérico: `findAll`, `findById`, `save`, `delete`, `findBy`; mapeo entidad↔`Map` con Jackson 3 (`tools.jackson`), sin nulos, saltando `@JsonIgnore`/`@Transient`, `LocalDateTime`→ISO-8601, `actualizadoEn` con `serverTimestamp()` | backend-coder | `.../integration/firebase/repository/FirestoreRepository.java` | 1.2 | El test de 1.10 pasa: round-trip entidad↔Map con `LocalDateTime`, nulos omitidos y `@Transient` excluido | PENDIENTE |
| 1.4 | `FirestoreVehiculosServices` (CRUD, UUID, 404) | backend-coder | `.../integration/firebase/service/FirestoreVehiculosServices.java` | 1.3 | Implementa `VehiculosServices` sin cambiar la interfaz; 404 en update/delete | PENDIENTE |
| 1.5 | `FirestoreServiciosServices` (CRUD, 404) | backend-coder | `.../integration/firebase/service/FirestoreServiciosServices.java` | 1.3 | Implementa `ServiciosServices`; 404 en update/delete | PENDIENTE |
| 1.6 | `FirestoreCitasServices` (estado validado, aprobar/rechazar, convertir cita→orden) | backend-coder | `.../integration/firebase/service/FirestoreCitasServices.java` | 1.3 | `aprobar`/`rechazar` exigen `PROGRAMADA` (409 si no); `convertir` genera `ORD-<año>-<n>`, `RECIBIDA` y cita `CONVERTIDA` | PENDIENTE |
| 1.7 | `FirestoreOrdenesServices` (CRUD + `getByVehiculo` + `getByTecnico`) | backend-coder | `.../integration/firebase/service/FirestoreOrdenesServices.java` | 1.3 | `getByVehiculo`/`getByTecnico` usan `findBy` (una sola consulta) | PENDIENTE |
| 1.8 | `FirestoreAdjuntoServices` (Cloudinary + metadatos en Firestore + pivote) | backend-coder | `.../integration/firebase/service/FirestoreAdjuntoServices.java` | 1.3 | Reutiliza `CloudinaryService` y `AdjuntoCategoria`; 5 MB, tipos permitidos, 20 por orden, 1 foto por vehículo; `eliminar` borra doc + Cloudinary | PENDIENTE |
| 1.9 | `application.yml`: excluir `DataSourceAutoConfiguration`, `HibernateJpaAutoConfiguration`, `JpaRepositoriesAutoConfiguration` (FQCN verificados para Spring Boot 4.1.1) y crear `application-jpa.yml` con perfil `jpa` | backend-coder | `DAM235-PROYECTO-API/src/main/resources/application.yml`, `.../application-jpa.yml` | 1.2 | La API arranca **sin DataSource**; con `--spring.profiles.active=jpa` la config JPA se reactiva | PENDIENTE |
| 1.10 | Test del mapeo entidad↔Map (nulls omitidos, `LocalDateTime` ISO, `@JsonIgnore`/`@Transient` excluidos, `actualizadoEn`) | test-writer | `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreMappingTest.java` | 1.3 | `mvnw.cmd test` pasa con los 4 asserts | PENDIENTE |
| 1.11 | Compilar y correr la suite | validator | — | 1.4–1.10 | `mvnw.cmd test` termina con `BUILD SUCCESSFUL` y los 46 tests viejos siguen verdes | PENDIENTE |

---

## Lote 2 — Auth y usuarios en Firestore

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 2.1 | `FirestoreUserDetailsService implements UserDetailsService` (`@Profile("!jpa")`) | backend-coder | `.../integration/firebase/service/FirestoreUserDetailsService.java` | 1.3 | `loadUserByUsername` construye el `UserDetails` con `passwordHash` y rol; lanza `UsernameNotFoundException` si no existe | PENDIENTE |
| 2.2 | `FirestoreAuthServices` (login vía `AuthenticationManager`, register BCrypt+UUID+409, `me` 404, `logout`, `verifyToken`) | backend-coder | `.../integration/firebase/service/FirestoreAuthServices.java` | 2.1 | Email duplicado → 409; credenciales malas → 401; `me` de un email inexistente → 404 | PENDIENTE |
| 2.3 | `FirestoreUsuariosServices` (`getAll(rol)`, `getById`) | backend-coder | `.../integration/firebase/service/FirestoreUsuariosServices.java` | 1.3 | `getAll(null)` devuelve todos; `getAll("cliente")` filtra; `getById` → 404 | PENDIENTE |
| 2.4 | `@Profile("jpa")` en `AuthServicesImpl`, `UsuariosServicesImpl`, `CustomUserDetailServices` y `DataSeeder` | patcher | `.../implementations/AuthServicesImpl.java`, `.../implementations/UsuariosServicesImpl.java`, `.../services/CustomUserDetailServices.java`, `.../configs/DataSeeder.java` | 2.2, 2.3 | Los 4 quedan desactivados en el perfil por defecto y activos en `jpa` | PENDIENTE |
| 2.5 | Tests de `FirestoreAuthServices` y `FirestoreUserDetailsService` con mocks | test-writer | `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreAuthServicesTest.java` | 2.2, 2.1 | `mvnw.cmd test` pasa: duplicado → 409, login ok → token, `me` inexistente → 404 | PENDIENTE |
| 2.6 | Suite completa + arranque sin DataSource | validator | — | 2.4, 2.5 | `mvnw.cmd test` verde; `mvnw.cmd spring-boot:run` arranca y `POST /api/auth/login` con un usuario sembrado responde 200 | PENDIENTE |

---

## Lote 3 — Talleres con coordenadas y seed

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 3.1 | `Taller`: añadir `latitud` Double y `longitud` Double (con sus annotations de validación) | backend-coder | `DAM235-PROYECTO-API/src/main/java/com/ues/dam/pits360/entities/Taller.java` | — | La entidad compila con los 2 campos nuevos; `GET /api/talleres` los devuelve | PENDIENTE |
| 3.2 | `FirestoreTalleresServices` (CRUD + `latitud`/`longitud`) | backend-coder | `.../integration/firebase/service/FirestoreTalleresServices.java` | 1.3 | Implementa `TalleresServices`; persiste y devuelve `latitud`/`longitud` | PENDIENTE |
| 3.3 | `FirestoreDataSeeder` idempotente: 3 usuarios (`pits360`), 2 talleres con coordenadas de San Salvador, 4 servicios, 2 vehículos, 2 citas, 2 órdenes | backend-coder | `.../integration/firebase/seed/FirestoreDataSeeder.java` | 2.2, 3.2 | Con `usuarios` vacío siembra; con `usuarios` con datos no duplica nada | PENDIENTE |
| 3.4 | `@Profile("jpa")` en `VehiculosServicesImpl`, `TalleresServicesImpl`, `ServiciosServicesImpl`, `CitasServicesImpl`, `OrdenesServicesImpl`, `AdjuntoServicesImpl` | patcher | los 6 archivos de `.../implementations/` | 1.4–1.8, 3.2 | Los 6 quedan desactivados por defecto y activos en `jpa` | PENDIENTE |
| 3.5 | Test del seeder (idempotencia) y de `FirestoreTalleresServices` | test-writer | `DAM235-PROYECTO-API/src/test/java/com/ues/dam/integration/firebase/FirestoreSeederTest.java` | 3.3 | `mvnw.cmd test` pasa: segundo `run` no duplica; el taller tiene `latitud != null` | PENDIENTE |
| 3.6 | Smoke test del API con Firestore real | validator | — | 3.4, 3.5 | `GET /api/talleres` devuelve 2 talleres con `latitud`/`longitud`; `POST /api/auth/login` con `cliente@pits360.com` / `pits360` devuelve token | PENDIENTE |

---

## Lote 4 — Android, criterio 2: splash, validaciones, recordar usuario, guardado local

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 4.1 | `AuthValidator`: email `Patterns.EMAIL_ADDRESS`, password `^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d]{8,}$`, nombre `trim().length() >= 7`, confirmación | mobile-coder | `app/src/main/java/com/dramos/pits360/data/AuthValidator.java` | — | Un test cubre los 5 casos inválidos del spec §9.1 | PENDIENTE |
| 4.2 | `fragment_login.xml`: `SwitchMaterial` "Recordar usuario" con id `switch_recordar` | ui-designer | `app/src/main/res/layout/fragment_login.xml` | — | El switch es visible, clicable y usa el estilo del design system | PENDIENTE |
| 4.3 | `LoginFragment`: validar con `AuthValidator`, precargar el email recordado y persistirlo/limpiarlo según el switch (`SharedPreferences` `pits360_prefs`) | mobile-coder | `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java` | 4.1, 4.2 | Email inválido o password de 6 → error en pantalla; con el switch activo, reabrir la app precarga el email | PENDIENTE |
| 4.4 | `UserEntity` (tabla `usuarios`: `email` PK, `nombre`, `password` SHA-256, `rol`, `pendiente_sincronizacion`) + `UsuarioDao` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/entity/UserEntity.java`, `app/src/main/java/com/dramos/pits360/data/dao/UsuarioDao.java` | 4.1 | El esquema generado tiene la tabla `usuarios` con las 5 columnas | PENDIENTE |
| 4.5 | `AppDatabase` a `version = 4`, registrar `UserEntity` y `UsuarioDao` (se conserva `fallbackToDestructiveMigration`) | mobile-coder | `app/src/main/java/com/dramos/pits360/data/db/AppDatabase.java` | 4.4 | La app arranca y `db.usuarioDao()` no lanza; el log de Room no reporta error de esquema | PENDIENTE |
| 4.6 | `RegistroFragment`: validaciones exactas de `AuthValidator` + registro en la API y fila local (SHA-256, `pendiente_sincronizacion = 0`) | mobile-coder | `app/src/main/java/com/dramos/pits360/ui/auth/RegistroFragment.java` | 4.1, 4.4 | Nombre de 6 → "al menos 7 caracteres"; password `abcdefg` → error alfanumérico; registro OK → fila en `usuarios` y documento en Firestore | PENDIENTE |
| 4.7 | Splash a 2–3 s (bajar `postDelayed` de 5000 a 2500 ms) | patcher | `app/src/main/java/com/dramos/pits360/ui/auth/SplashFragment.java` | — | El `postDelayed` usa `2500` y la navegación ocurre en ese tiempo | PENDIENTE |
| 4.8 | Test de `AuthValidator` (JUnit puro) | test-writer | `app/src/test/java/com/dramos/pits360/data/AuthValidatorTest.java` | 4.1 | `.\gradlew.bat test` pasa con los 5 casos | PENDIENTE |
| 4.9 | Compilar y correr tests de la app | validator | — | 4.3–4.8 | `.\gradlew.bat assembleDebug` y `.\gradlew.bat test` terminan con `BUILD SUCCESSFUL` | PENDIENTE |

---

## Lote 5 — Android, criterio 3: CRUD de vehículos en local + API/Firestore

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 5.1 | `VehiculoEntity`: añadir `estadoSincronizacion` y `actualizadoEn` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/entity/VehiculoEntity.java` | — | Compila; Room genera las 2 columnas nuevas | PENDIENTE |
| 5.2 | `VehiculoDao`: filtrar `PENDING_DELETE` en `observeAll`/`getAll` y añadir `getPendientes()` + `countPendientes()` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/dao/VehiculoDao.java` | 5.1 | Un vehículo `PENDING_DELETE` no aparece en `getAll()`; `countPendientes()` cuenta los `!= SYNCED` | PENDIENTE |
| 5.3 | `Pits360Api`: añadir `PUT vehiculos/{id}` y `DELETE vehiculos/{id}` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/api/Pits360Api.java` | — | Los 2 métodos compilan y apuntan a rutas que la API ya expone | PENDIENTE |
| 5.4 | `VehiculoRepository` + `VehiculoRepositoryImpl`: CRUD offline-first (Room primero, API después), `contarPendientes`, `subirPendientes` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/VehiculoRepository.java`, `.../VehiculoRepositoryImpl.java` | 5.2, 5.3 | Sin red: crear → `PENDING_CREATE`, editar → `PENDING_UPDATE`, eliminar → `PENDING_DELETE`; con red: `SYNCED` | PENDIENTE |
| 5.5 | `DetalleVehiculoFragment` + layout: botones **Editar** y **Eliminar** (con confirmación) | ui-designer + mobile-coder | `app/src/main/java/com/dramos/pits360/ui/cliente/DetalleVehiculoFragment.java`, `app/src/main/res/layout/fragment_detalle_vehiculo.xml` | 5.4 | Editar y guardar refleja el cambio en la ficha; eliminar desaparece de Garaje | PENDIENTE |
| 5.6 | `AnadirVehiculoFragment`: guardar con el repo nuevo y mostrar el aviso de pendiente cuando quede `PENDING_*` | mobile-coder | `app/src/main/java/com/dramos/pits360/ui/cliente/AnadirVehiculoFragment.java` | 5.4 | Sin red, guardar muestra el aviso y el vehículo aparece en Garaje | PENDIENTE |
| 5.7 | `VehiculoAdapter` + `item_vehiculo.xml`: pill de estado por fila (`Sincronizado` / `Pendiente`) | ui-designer | `app/src/main/java/com/dramos/pits360/ui/cliente/adapter/VehiculoAdapter.java`, `app/src/main/res/layout/item_vehiculo.xml` | 5.4 | Un vehículo pendiente muestra "Pendiente" y uno sincronizado "Sincronizado" | PENDIENTE |
| 5.8 | Test Room del contrato de estados | test-writer | `app/src/test/java/com/dramos/pits360/data/VehiculoDaoTest.java` | 5.2 | `.\gradlew.bat test` pasa: `PENDING_DELETE` excluido y contador correcto | PENDIENTE |
| 5.9 | Compilar y correr tests | validator | — | 5.5–5.8 | `.\gradlew.bat assembleDebug` y `.\gradlew.bat test` en verde | PENDIENTE |

---

## Lote 6 — Android, criterio 4: offline real, contador y reintento en Perfil

| ID | Tarea | Agentes | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 6.1 | `SyncStates`: constantes `String` `SYNCED`, `PENDING_CREATE`, `PENDING_UPDATE`, `PENDING_DELETE` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/sync/SyncStates.java` | — | Existen las 4 constantes como `String` | PENDIENTE |
| 6.2 | `SyncRepository.pushPendingChanges`: recorrer pendientes de `usuarios` y `vehiculos`, subirlos a la API y actualizar estados | mobile-coder | `app/src/main/java/com/dramos/pits360/data/sync/SyncRepository.java` | 5.4, 6.1 | Con 2 pendientes, el push los sube y deja el contador en 0; sin red no cambia estados | PENDIENTE |
| 6.3 | `fragment_perfil_cliente.xml`: tarjeta "Sincronización" (contador + botón) y formulario de edición de nombre/password | ui-designer | `app/src/main/res/layout/fragment_perfil_cliente.xml` | — | La tarjeta muestra `Pendientes: N` y el botón "Sincronizar datos pendientes con la nube" | PENDIENTE |
| 6.4 | `PerfilClienteFragment`: contador, botón de sincronizar, reintento en `onResume` y guardar nombre/password (con `AuthValidator`) | mobile-coder | `app/src/main/java/com/dramos/pits360/ui/cliente/PerfilClienteFragment.java` | 6.2, 6.3 | Con red recuperada, entrar al perfil sube los pendientes; editar el nombre con 6 caracteres muestra error | PENDIENTE |
| 6.5 | `TecnicoPerfilFragment`: mismo bloque de sincronización (reutiliza el layout) | patcher | `app/src/main/java/com/dramos/pits360/ui/tecnico/TecnicoPerfilFragment.java` | 6.2 | El perfil del técnico muestra el contador y sincroniza | PENDIENTE |
| 6.6 | `SyncWorker`: ejecutar el push de pendientes además del pull | patcher | `app/src/main/java/com/dramos/pits360/data/sync/SyncWorker.java` | 6.2 | Con red y pendientes, el worker deja el contador en 0 | PENDIENTE |
| 6.7 | Test del gestor de pendientes | test-writer | `app/src/test/java/com/dramos/pits360/data/SyncRepositoryTest.java` | 6.2 | `.\gradlew.bat test` pasa: 1 caso con red (sube y limpia) y 1 sin red (no cambia) | PENDIENTE |
| 6.8 | Compilar y correr tests | validator | — | 6.4–6.7 | `.\gradlew.bat assembleDebug` y `.\gradlew.bat test` en verde | PENDIENTE |

---

## Lote 7 — Android, criterio 5: mapa de Google

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 7.1 | `TallerEntity` y modelo `Taller`: añadir `latitud` y `longitud` | mobile-coder | `app/src/main/java/com/dramos/pits360/data/entity/TallerEntity.java`, `app/src/main/java/com/dramos/pits360/model/Taller.java` | 3.1 | Compila; los constructores y el mapeo incluyen las coordenadas | PENDIENTE |
| 7.2 | Seed local con coordenadas de San Salvador (`FakeTallerRepository` y el seed de `TallerRepositoryImpl`) | mobile-coder | `app/src/main/java/com/dramos/pits360/data/fake/FakeTallerRepository.java`, `app/src/main/java/com/dramos/pits360/data/TallerRepositoryImpl.java` | 7.1 | Los talleres del seed tienen `latitud != 0 && longitud != 0` | PENDIENTE |
| 7.3 | `fragment_map.xml` con `SupportMapFragment` (`@+id/map`) | ui-designer | `app/src/main/res/layout/fragment_map.xml` | 0.5 | El mapa renderiza sin el recuadro gris de "API key missing" | PENDIENTE |
| 7.4 | `MapFragment`: leer talleres de Room, sembrar si está vacío, pintar marcadores y centrar la cámara (zoom 15, o 12 sin coordenadas) | mobile-coder | `app/src/main/java/com/dramos/pits360/ui/cliente/MapFragment.java` | 7.2, 7.3 | Al menos 1 marcador visible con el nombre del taller y la cámara centrada | PENDIENTE |
| 7.5 | `nav_graph.xml`: destino `mapFragment` con argumento opcional `tallerId` y acciones desde `homeFragment` y `detalleTallerFragment` | mobile-coder | `app/src/main/res/navigation/nav_graph.xml` | 7.4 | Navegar por id de acción no lanza `IllegalArgumentException` | PENDIENTE |
| 7.6 | `MainActivity`: `mapFragment` como `ROLE_CLIENTE` y mapeado a la pestaña Directorio | patcher | `app/src/main/java/com/dramos/pits360/MainActivity.java` | 7.5 | Al abrir el mapa, la bottom nav muestra Directorio seleccionado | PENDIENTE |
| 7.7 | `drawer_cliente.xml`: ítem "Mapa del proyecto" con id `mapFragment` | ui-designer | `app/src/main/res/menu/drawer_cliente.xml` | 7.6 | El drawer abre el mapa desde el Home | PENDIENTE |
| 7.8 | `DetalleTallerFragment`: el botón "Ver en mapa" (`btnMapas`) navega al mapa con el `tallerId` | patcher | `app/src/main/java/com/dramos/pits360/ui/cliente/DetalleTallerFragment.java` | 7.5 | Pulsar "Ver en mapa" abre el mapa centrado en ese taller | PENDIENTE |
| 7.9 | `AndroidManifest.xml`: `meta-data com.google.android.geo.API_KEY`; `play-services-maps` en el version catalog | mobile-coder | `app/src/main/AndroidManifest.xml`, `gradle/libs.versions.toml` | 0.5 | El mapa renderiza con la key restringida; `assembleDebug` compila | PENDIENTE |
| 7.10 | Compilar y correr tests | validator | — | 7.3–7.9 | `.\gradlew.bat assembleDebug` y `.\gradlew.bat test` en verde | PENDIENTE |

---

## Lote 8 — Verificación y demo

| ID | Tarea | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
| :-- | :--- | :--- | :--- | :-- | :--- | :-- |
| 8.1 | Compilar todo: `mvnw.cmd test` en la API y `.\gradlew.bat assembleDebug` + `.\gradlew.bat test` en la app | validator | — | 1–7 | Los 3 comandos terminan con `BUILD SUCCESSFUL`; se pega la salida textual | PENDIENTE |
| 8.2 | Prueba de vuelo: login → CRUD vehículo → consola Firestore; modo avión → CRUD → contador → sincronizar → contador 0 | validator | — | 8.1 | Capturas o transcripción de cada paso; documentos finales visibles en consola | PENDIENTE |
| 8.3 | Revisión del diff completo contra la rúbrica y el spec (validaciones exactas, estados, seguridad, no-clobber, controllers intactos) | reviewer | — | 8.1 | Veredicto `APROBADO` o lista de cambios con `archivo:línea` | PENDIENTE |
| 8.4 | Corregir los hallazgos del reviewer | patcher | los archivos señalados | 8.3 | El reviewer re-revisa y aprueba | PENDIENTE |
| 8.5 | Grabar el video de ≤ 5 min siguiendo el guion | usuario | — | 8.2, 8.4 | `.mp4` con los 5 criterios demostrados en el orden del guion | PENDIENTE |

---

## Orden de ejecución y paralelismo

- **Serie dura:** Lote 0 → 1.1 → 1.2 → 1.3 → (1.4–1.9 en paralelo) → Lote 2 → Lote 3 →
  Lotes 4, 5, 6, 7 → Lote 8.
- **Paralelo dentro del Lote 1:** 1.4, 1.5, 1.6, 1.7 y 1.8 (servicios distintos, archivos
  distintos) con 1.9 y 1.10; todos dependen solo de 1.3.
- **Paralelo en el Lote 2:** 2.1 con 2.3; 2.2 depende de 2.1.
- **Paralelo en Android:** 4.1 con 4.2 y 4.7; 5.1 con 5.3; 6.1 con 6.3; 7.1 con 7.3.
- **Serie dura Android:** Lote 5 antes del Lote 6 (el push de pendientes necesita el CRUD).
- **Ruta crítica:** 0.3 → 1.1 → 1.2 → 1.3 → 2.1 → 2.2 → 3.3 → 3.6 → 4.1 → 4.3 → 5.4 →
  6.2 → 6.4 → 7.4 → 8.1 → 8.2.

## Riesgos del plan (1 línea cada uno)

- Sin `FIREBASE_SERVICE_ACCOUNT_PATH` la API no arranca: Lote 0 bloqueante y fail-fast en 1.2.
- La cuenta de servicio necesita rol con acceso a Firestore: se verifica en 0.2 y 3.6.
- Latencia extra por escritura remota: la app escribe primero en Room y sincroniza después.
- El `lat/lng` cambia `TallerEntity` y exige migración destructiva: aceptado, el primer arranque re-siembra.
- La app depende de la API levantada para escribir en la nube: es el diseño pedido; el guion lo menciona.
- Los FQCN de las exclusiones de autoconfiguración cambian en Spring Boot 4: 1.9 los verifica antes de fijarlos.

## Matriz de criterios (resumen)

| # | Criterio | Ítems que lo cubren |
| :-- | :--- | :-- |
| 1 | Splash de bienvenida (5%) | 4.7 |
| 2 | Login + registro + recordar + validaciones + local (15%) | 4.1–4.8 |
| 3 | CRUD de una entidad en local y nube (40%) | 3.2, 3.3, 5.1–5.9 |
| 4 | Offline + sincronización (25%) | 6.1–6.8 |
| 5 | Mapa con punto de referencia (15%) | 7.1–7.10 |

Matriz extendida con la rúbrica del proyecto: `20-10-2026-guion-y-matriz-parcial-firebase.md`.
