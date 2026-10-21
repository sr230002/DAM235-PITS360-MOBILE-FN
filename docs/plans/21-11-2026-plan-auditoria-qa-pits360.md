# Plan: Auditoría QA completa Pits360 — estática + dinámica E2E (6 fases)
- Fecha: 21-11-2026 · Tamaño: L · Stack: Android (Java/XML Views, Room, Retrofit, WorkManager, AGP 9.2.1) + Spring Boot 4.1.1 (Java 21, Neon PostgreSQL, Cloudinary) · Spec: n/a (auditoría, sin cambios de código)
- Estado global: ✅ Completado (9/9 tareas) · Agentes usados: 4/10 · Auditoría entregada con revisión de calidad

## Supuestos y decisiones
- **Entorno** (fuente: `docs/ESTADO-ACTUAL.md` §6-7 + plan 03-11):
  - API: `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO-API`, arranque `$env:JAVA_HOME="C:\Program Files\Java\jdk-21"; .\mvnw.cmd spring-boot:run`, sirve en `http://localhost:8080/api`, necesita `.env` (Neon, JWT, Cloudinary).
  - Neon: proyecto `DAM235-GUIA1` (`bitter-scene-11232996`), DB `pits360`, 11 tablas.
  - Emulador: `Pixel_10_Pro_XL` (Android 17, `emulator-5554`). App: Base_URL emulador `10.0.2.2`.
  - Usuarios demo, password `pits360`, login por campo `email`: `cliente@pits360.com`, `tecnico@pits360.com`, `admin@pits360.com`.
  - curl local necesita `--noproxy "*"`.
- **Entregable**: informe de auditoría (sin cambios de código). Código solo como sugerencia dentro del informe.
- **Sesión previa 03-11** dejó Lote 4 E2E (offline sync, temas, roles) sin terminar; esta auditoría lo ejecuta y amplía.
- Fases dinámicas las conduce el orquestador vía MCP `mobile-next` + `neon`; estáticas vía `repo-reader`.

## Tablero de seguimiento (DAG)
| ID | Tarea | Agente | Archivos/Recursos | Deps | Estado | Sesión |
|---|---|---|---|---|---|---|
| T1 | Entorno: API :8080, emulador Pixel_10_Pro_XL, APK debug instalado, Neon accesible | orquestador (shell/MCP) | mvnw, gradlew, MCPs | - | hecho | - |
| T2 | FASE 1 estática app: datos quemados, secretos, sync, imágenes, temas | repo-reader | DAM235-PROYECTO/app/** | - | hecho | ses_dff2ee069ffeVo3w0aj5P7ujNR |
| T3 | FASE 1/2 estática API: RBAC enforcement, seed, Cloudinary, idempotencia sync | repo-reader | DAM235-PROYECTO-API/src/** | - | hecho | ses_dff2ee05bffe9bS6CVaWpgXDPN |
| T4 | FASE 1 rúbrica: requisitos cumplidos/faltantes vs docs | repo-reader | rubrica.md (hermano, RO) + docs app | - | hecho | ses_dff2ee054ffeNUUFpLKuARs5o8 |
| T5 | FASE 2 dinámica: RBAC 3 roles + segmentación + accesos cruzados | orquestador (mobile-next) | emulador + API | T1 | hecho | - |
| T6 | FASE 3 dinámica: offline-first, flujos sin red, sync worker 1 min, sin duplicados | orquestador (mobile-next + neon + logcat) | emulador + Neon `pits360` | T1 | hecho | - |
| T7 | FASE 4 dinámica: Cloudinary, skeleton, fallback offline | orquestador (mobile-next) | emulador | T1 | hecho | - |
| T8 | FASE 5 dinámica: tema claro/oscuro en todas las pantallas de 3 roles | orquestador (mobile-next) | emulador | T1 | hecho | - |
| T9 | FASE 6: informe estructurado + revisión de calidad | orquestador + reviewer | docs/audits/ | T2-T8 | en_curso | - |

## Lotes
### Lote 1 — Entorno [x]
- [x] 1.1 (T1) API corriendo en :8080 · emulador arrancado · APK debug instalado · Neon `pits360` consultable · ✔ login 3 roles OK (password real `Usuario2026$`, docs decían `pits360`)

### Lote 2 — FASE 1 estática [x]
- [x] 2.1 (T2) Auditoría estática app — repo-reader · ✔ secretos en raíz (`api-key-maps`, `google-services.json`), password en claro en prefs (`LoginFragment`), push offline solo vehículos, worker real 15 min (no 1 min)
- [x] 2.2 (T3) Auditoría estática API — repo-reader · ✔ `@PreAuthorize` en 30+ métodos; `/adjuntos` sin dueño; `forgot-password` devuelve clave temporal; sync sin idempotencia (UUID cliente ignorado)
- [x] 2.3 (T4) Validación rúbrica — repo-reader · ✔ IaaS/Play Store/refresh token incumplidos; histórico vehículo y repuestos parciales; sync bidireccional parcial

### Lote 3 — FASE 2 RBAC dinámico [x]
- [x] 3.1 (T5) Login 3 roles, navegación/menús por rol, segmentación de datos, intentos de acceso cruzado · ✔ UI por rol OK (cliente 5 tabs / técnico 3 / admin 5); segmentación verificada contra Neon (técnico ve 2/5 órdenes asignadas); HTTP cruzado: 403 en `/usuarios`, `/talleres` POST, `/vehiculos` POST, `/citas/aprobar`, `/ordenes/tecnico` ajeno; 401 sin token; **IDOR vivo en `/adjuntos/vehiculo/{ajeno}` (200)**; 400-before-403 con body inválido (menor)

### Lote 4 — FASE 3 offline-first + sync [x]
- [x] 4.1 (T6) Offline: lectura local-first ✓ (Garaje/Directorio/Perfil desde Room) · creación vehículo offline ✓ (`OFF-001` → Room `PENDING_CREATE`, contador "Pendientes: 1") · login offline ✗ ("Error de red: Failed to connect to /10.0.2.2:8080") · cambio contraseña offline ✗ (`PUT /perfil` directo → `ConnectException`, sin cola; logcat 19:35:26) · cita offline ✗ (slots "Sin conexión", sin cache/cola) · reconnect → sync automática ✓ (Room `SYNCED`, Neon 9 vehículos, 0 duplicados, `usuario_id` correcto) · worker real: 15 min periódico + runNow al reconectar (NO 1 min: mínimo de WorkManager)

### Lote 5 — FASE 4 imágenes + FASE 5 temas [x]
- [x] 5.1 (T7) Cloudinary dinámico ✓ (fotoUrl talleres + 4 adjuntos en Neon, `res.cloudinary.com/djqtf9mwo`) · skeleton estático ✓ (`ImagenRemota.java:39-66`) · ✗ hallazgo: `iv_foto` colapsa ~47px offline (salto de layout) + `bg_skeleton` claro en dark
- [x] 5.2 (T8) Dark mode sistema + in-app toggle ✓ (label flip + persistencia) · 8 screenshots evidencia en `%TEMP%\opencode\pits360-audit\screens\` · ilegibles ya identificados por T2 (6 tokens night faltantes, archivo:línea)

### Lote 6 — FASE 6 informe [~]
- [x] 6.1 (T9) Informe completo en `docs/audits/21-11-2026-auditoria-qa-pits360.md` (flujos OK, errores críticos E-01..E-20, quemados, plan P0/P1/P2 con código sugerido)
- [x] 6.2 reviewer valida hallazgos/informe · ✔ veredicto: 19/20 claims verificados contra código (±0 líneas); 1 hallazgo retirado (E-10 colapso iv_foto: medición de tarjeta recortada, no bug), 2 faltantes añadidos (E-14b enumeración, E-21 envelope), 3 snippets §6 corregidos a helpers reales (`HandlerResponse.ok`, `new ApiException`, `RoleAuthorities.rolAutenticado`)

## Verificación final
- [x] 6 fases ejecutadas con evidencia · [x] reviewer · [x] reporte al usuario

## Registro (log)
- 21-11-2026 · inicio · plan creado; entorno + 3 repo-readers lanzados en paralelo
- 21-11-2026 · APK `assembleDebug` OK (21s, up-to-date) · Neon `pits360` OK (8 usuarios: 3 demo + 5 test)
- 21-11-2026 · modelo free longcat ratelimit → subagentes conmutados a deepseek-v4.1-flash
- 21-11-2026 · emulador falló: `ANDROID_SDK_ROOT=C:\Android\sdk` inválido → relanzado con env correcto
- 21-11-2026 · T2/T3/T4 hechos · informes estáticos completos recibidos
- 21-11-2026 · FASE 2 (T5) hecha · 3 roles UI OK + segmentación Neon verificada + HTTP cruzado (403 OK; IDOR `/adjuntos` vivo; 400-before-403 menor) · hallazgo: login offline falla ("Error de red") pese a aviso "Modo offline disponible" · hallazgo: card Auxilio Vial "ambos vehículos" quemada
- 21-11-2026 · emulador matado por timeout 600s a mitad de form offline → relanzado con timeout 1h (`-no-snapshot-save`); datos de app persisten (Room)
- 21-11-2026 · FASE 3 (T6) hecha · OFF-001 PENDING_CREATE → SYNCED tras reconectar; Neon 9 vehículos, 0 duplicados · worker real 15 min + runNow (no 1 min, límite WorkManager) · password offline sin cola (logcat ConnectException) · cita offline "Sin conexión"
- 21-11-2026 · FASE 4 (T7): Cloudinary verificado en vivo (talleres + adjuntos) · hallazgo colapso iv_foto offline
- 21-11-2026 · FASE 5 (T8): night mode + toggle in-app verificados; 8 screenshots guardados ·
- 21-11-2026 · E-01 confirmado en vivo: forgot-password devuelve passwordTemporal → password cliente rota → API reiniciada → asegurarSeed restaura → login verificado OK
- 21-11-2026 · informe final escrito; reviewer despachado
- 21-11-2026 · reviewer: CAMBIOS REQUERIDOS (editorial) → aplicadas 6 correcciones al informe (E-10 retirado, E-14b/E-21/E-22 añadidos, snippets con helpers reales) · plan completado
