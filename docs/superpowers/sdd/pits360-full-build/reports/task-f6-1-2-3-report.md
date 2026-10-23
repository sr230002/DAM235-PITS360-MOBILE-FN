# Task F6.1 + F6.2 + F6.3 — Data Layer Report

**Status:** DONE_WITH_CONCERNS
**Date:** 2026-09-27
**Verification:** `.\gradlew.bat assembleDebug --no-daemon -q` ✅ · `.\gradlew.bat test --no-daemon -q` ✅

## F6.1 — Room entities + DAOs + AppDatabase ✅

Created `app/src/main/java/com/dramos/pits360/data/entity/`:
- `VehiculoEntity` (id, placa, marca, modelo, anio, kilometraje) — table `vehiculos`
- `OrdenEntity` (id, numero, estado, vehiculoId, tallerId, fecha, total) — table `ordenes`
- `CitaEntity` (id, fecha, hora, estado, vehiculoId, tallerId) — table `citas`
- `TallerEntity` (id, nombre, direccion, telefono, rating) — table `talleres`
- `ServicioEntity` (id, nombre, descripcion, precio, duracion) — table `servicios`

Rewrote 5 DAOs in `data/dao/` as Room `@Dao` interfaces: `observeAll()` (LiveData), `getAll()`, `getById()`, `insert()`, `insertAll()` (REPLACE), `update()`, `delete()`.

Rewrote `data/db/AppDatabase.java`: `@Database(version=1, exportSchema=false)`, double-checked singleton, `fallbackToDestructiveMigration()`, db name `pits360.db`.

## F6.2 — Retrofit + OkHttp + JWT ✅

Created `data/api/`:
- `Pits360Api` — `login`, `register`, `getVehiculos`, `getOrdenes`, `getCitas`, `getTalleres`, `getServicios`
- `dto/LoginRequest`, `dto/LoginResponse`
- `TokenStore` — SharedPreferences JWT persistence
- `AuthInterceptor` — adds `Authorization: Bearer <token>`
- `RetrofitClient` — singleton, OkHttp + logging + AuthInterceptor, Gson, base URL `http://10.0.2.2:8080/api/`

Created repositories:
- `data/AuthRepositoryImpl` — login/register via REST, saves token
- `data/VehiculoRepositoryImpl` — REST fetch + Room cache; serves from cache when offline

Manifest: added `INTERNET` + `ACCESS_NETWORK_STATE` permissions, `usesCleartextTraffic="true"` (dev base URL is http).

## F6.3 — WorkManager sync ✅

Created `data/sync/`:
- `SyncStatus` — LiveData<State> (SYNCING, SYNCED, ERROR, OFFLINE) + pending-count LiveData
- `SyncRepository` — connectivity check, sequential pull of all 5 resources → Room upsert, offline queue (`enqueueChange`), status publishing
- `SyncWorker` — periodic 15 min, network constraint, `Result.retry()` on ERROR; `schedule()` called from `MainActivity.onCreate`

## Deviations from brief (concerns)

1. **KSP version changed**: brief specified `2.0.0-1.0.21`. AGP 9.2.1 has **built-in Kotlin 2.2.10** — KSP 2.0.0-1.0.21 and 1.9.21-1.0.15 both fail with NPE (no Kotlin plugin on classpath), and applying `kotlin.android` conflicts with AGP's built-in Kotlin (`kotlin` extension already registered). Final working combo: **KSP 2.2.10-2.0.2** (matches embedded Kotlin 2.2.10), no kotlin plugin.
2. **`android.disallowKotlinSourceSets=false`** added to `gradle.properties` — KSP 2.2.10-2.0.2 routes generated sources through `kotlin.sourceSets`, which AGP 9 built-in Kotlin rejects. This is Google's documented suppression flag for this exact error.
3. **Offline queue is in-memory** (`ArrayDeque` in SyncRepository). API exposes no POST/PUT endpoints yet, so `pushPendingChanges()` clears the queue after a successful pull. Queue is lost on process death — needs a Room table when push endpoints exist.
4. **No foreign keys** on `OrdenEntity.vehiculoId/tallerId` / `CitaEntity.*Id` — brief specified flattened fields; noted for future enforcement.
5. **Base URL hardcoded** as `RetrofitClient.BASE_URL` constant (per "por ahora mock/localhost").

## Files changed

**Modified:** `gradle/libs.versions.toml`, `build.gradle.kts` (root), `app/build.gradle.kts`, `gradle.properties`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/dramos/pits360/MainActivity.java`, 5 DAOs, `data/db/AppDatabase.java`

**Created:** 5 entities, `data/api/` (Pits360Api, RetrofitClient, AuthInterceptor, TokenStore, dto/LoginRequest, dto/LoginResponse), `data/AuthRepositoryImpl.java`, `data/VehiculoRepositoryImpl.java`, `data/sync/` (SyncWorker, SyncRepository, SyncStatus)
