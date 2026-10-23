# Plan: Revisión Integral, Cero Datos Quemados, Sync Offline/Online y Verificación E2E (Neon + Mobile-Next)
- Fecha: 03-11-2026 · Tamaño: L · Stack: Android (Java/Room/Retrofit/WorkManager) + Spring Boot 4.1.1 (Java 21/Neon PostgreSQL) · Spec: `docs/superpowers/specs/2026-11-02-pits360-flujos-completos-design.md`
- Estado global: 🟡 En progreso (1/4 lotes) · Agentes usados: 4/10

## Supuestos y decisiones
- **Autonomía total delegada por el usuario**: se toman las mejores decisiones técnicas recomendadas para garantizar 100% de funcionalidad real de pies a cabeza.
- **Base de datos Neon**: verificada vía MCP `neon` en el proyecto `DAM235-GUIA1` (`bitter-scene-11232996`), base de datos `pits360`, con las 11 tablas activas (`usuarios`, `talleres`, `servicios`, `vehiculos`, `citas`, `ordenes`, `horarios_taller`, `pagos`, `orden_eventos`, `orden_adjunto`, `adjunto`).
- **MCP Mobile-Next**: reparado el binario `mobilecli-windows-amd64.exe` en caché `_npx` (reemplazado por build estático `0.1.64` sin dependencia DLL faltante) y conectado al emulador `Pixel_10_Pro_XL` (Android 17, `emulator-5554`).
- **Eliminación de datos quemados**:
  - `TecnicoPerfilFragment` + `fragment_tecnico_perfil.xml`: enlazar dinámicamente nombre, iniciales, correo, teléfono, taller/turno, estado de red offline/online y estadísticas reales de órdenes (`OrdenRepository`) en lugar de los strings estáticos de Roberto Alvarado.
  - `PerfilClienteFragment`: calcular el badge de estado de cada vehículo ("Próx. mant." vs "Al día") según el kilometraje real (`kilometraje >= 45000`) en vez del índice `i == 0`.
  - `CatalogoFragment`: usar el campo real `servicio.categoria` y `servicio.duracion` de la API/SQLite para los filtros Express y Diagnósticos.
  - `DetalleVehiculoFragment`: generar/mostrar identificador técnico dinámico por vehículo en `tv_vin` en lugar de mostrar siempre el mismo texto estático.
- **Sincronización Offline/Online y SQLite**:
  - Reactivar en `MainActivity` el `registerNetworkCallback()` y `SyncWorker.schedule(this)` para que al recuperar conectividad o periódicamente se sincronicen automáticamente con la API los cambios pendientes en SQLite (`Room`).
  - En `PerfilClienteFragment`, disparar `intentarAutoSync()` cuando hay pendientes y red disponible, y al sincronizar ejecutar también `syncRepository.syncAll()` para refrescar todas las tablas locales.

## Tablero de seguimiento (DAG)
| ID | Tarea | Agente | Archivos | Deps | Estado | Sesión |
|---|---|---|---|---|---|---|
| T1 | Auditoría inicial repo, Neon MCP, Mobile-Next MCP y tests base | `repo-reader`, `validator` | `DAM235-PROYECTO`, `DAM235-PROYECTO-API` | - | hecho | `ses_e5b526696ffe3bY1OwB2SJEwOP` |
| T2 | Eliminar datos quemados en UI (`TecnicoPerfilFragment`, `PerfilClienteFragment`, `CatalogoFragment`, `DetalleVehiculoFragment`) y activar auto-sync offline->online (`MainActivity`, `SyncWorker`) | `mobile-coder` | `MainActivity.java`, `TecnicoPerfilFragment.java`, `fragment_tecnico_perfil.xml`, `PerfilClienteFragment.java`, `CatalogoFragment.java`, `DetalleVehiculoFragment.java` | T1 | hecho | `ses_e5b3d809affeR5czQIDqEhv050` |
| T3 | Validación de compilación, tests unitarios y tests de sincronización/migración | `validator` | `app/src/test/**` | T2 | hecho | `ses_e5b3d809affeR5czQIDqEhv050` |
| T4 | Pruebas E2E en vivo en emulador con `mobile-next` MCP y `neon` MCP (roles Admin, Cliente, Técnico, temas claro/oscuro, flujo offline SQLite -> online sync) + revisión final `reviewer` | `reviewer` + MCPs | APK debug en `Pixel_10_Pro_XL` + DB `pits360` | T3 | en_curso | - |

## Lote 1 — Diagnóstico y Preparación de Entorno [x]
- [x] 1.1 Mapear repositorios `DAM235-PROYECTO` y `DAM235-PROYECTO-API` — `repo-reader` · ✔ validado
- [x] 1.2 Verificar compilación y suites unitarias (Android 36/36, API 195/195) — `validator` · ✔ validado
- [x] 1.3 Conectar Neon MCP (`pits360` DB) y reparar `mobile-next` MCP en `Pixel_10_Pro_XL` + levantar API en `:8080` · ✔ validado

## Lote 2 — Corrección de Datos Quemados y Sincronización Offline/Online [x]
- [x] 2.1 Conectar `TecnicoPerfilFragment`, `PerfilClienteFragment`, `CatalogoFragment`, `DetalleVehiculoFragment` a datos reales y activar sync automático al recuperar red en `MainActivity`/`SyncWorker` — `mobile-coder` · ✔ validado (`assembleDebug test` 36/36)

## Lote 3 — Compilación y Pruebas Automatizadas [x]
- [x] 3.1 Ejecutar `./gradlew.bat assembleDebug test` y verificar 0 regresiones — `validator` · ✔ validado (36/36 tests OK)

## Lote 4 — Verificación E2E en Emulador (`mobile-next`) + Base de Datos (`neon`) + Revisión (`reviewer`) [~]
- [~] 4.1 Instalar APK en `Pixel_10_Pro_XL` y probar flujos Cliente, Técnico y Admin + cambio de tema claro/oscuro con `mobile-next`
- [ ] 4.2 Probar flujo Offline (modo avión / sin red -> crear vehículo en SQLite -> reconectar red -> verificar sync en Neon PostgreSQL con `neon` MCP)
- [ ] 4.3 Revisión de calidad y seguridad del diff — `reviewer`

## Verificación final
- [ ] validator OK · [ ] reviewer APROBADO · [ ] reporte al usuario

## Registro (log)
- 03-11-2026 · 1.1-1.3 hechos · Android 36/36 tests OK, API 195/195 tests OK, API corriendo en `:8080`, Neon `pits360` verificada (11 tablas), `mobile-next` conectado a `Pixel_10_Pro_XL`.
