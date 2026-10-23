# Pits360 — Estado del proyecto y guía para continuar

**Fecha:** 17-10-2026 (día) · **Autor:** sesión de orquestación (DramosOrke, OpenCode)
**Uso:** leer este archivo primero al abrir una sesión nueva. Es el handoff. Planes: cierre del proyecto (`docs/plans/17-10-2026-plan-cierre-proyecto-pits360.md`, ✅ completado) y bugs UX (`docs/plans/17-10-2026-plan-bugs-ux-dispositivo.md`, ✅ completado).

---

## 1. Los dos proyectos

| Proyecto | Ruta | Stack |
|---|---|---|
| App Android **Pits360** | `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO` | Java, XML Views, Material 3, Navigation, Retrofit, Room, minSdk 24, AGP 9.2.1 (JDK 21 para Gradle) |
| API REST **Pits360** | `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO-API` | **Maven** + Spring Boot **4.1.1**, Java 21, PostgreSQL (Neon), JWT, Cloudinary |

Referencia de solo lectura (proyecto anterior del alumno): `DAM235-PITS360`, `dawFinalProyect`. Guía (PDF): `DAM235-PITS360\DAM235 - PITS360 - SR23002 + IC23005.pdf`.

---

## 2. Dónde está cada cosa

- **Plan del cierre (vigente, con log):** `docs/plans/17-10-2026-plan-cierre-proyecto-pits360.md`.
- Plan F1/F2 (histórico): `docs/plans/17-10-2026-plan-splash-logo-imagenes.md`.
- **Anexos del cierre:** contrato API nuevos endpoints `17-10-2026-anexo-a-contrato-api.md` · capa de datos app `17-10-2026-anexo-b-capa-datos-app.md` · auditoría UI Figma `17-10-2026-anexo-c-ui-figma.md`.
- **Auditoría de requisitos (REQ):** `docs/auditoria-requisitos.md`.
- Specs: `16-10-2026-spec-pits360-api.md`, `docs/superpowers/specs/pits360-design-spec.md`.
- Construcción por fases (histórico): `docs/superpowers/sdd/pits360-full-build/`.

---

## 3. Hecho y verificado (con evidencia)

### API (backend)
- Auth JWT + CRUD + envelope `{data,message,method}` + `DataSeeder` · **46 tests verdes** (`.\mvnw.cmd test`).
- **Endpoints nuevos E1-E9** (anexo A): `GET /auth/me`, `GET /usuarios?rol=`, `GET /usuarios/{id}`, `GET /citas?estado=`, `POST /citas/{id}/aprobar|rechazar|convertir`, `GET /ordenes/vehiculo/{id}`, `GET /ordenes/tecnico/{id}`. Campos nuevos en `Orden` (`tecnicoId`, `citaId`, `nota`, `trabajos`, `metodoPago`, `avance`).
- **Smoke real verificado** (17-10): login→me ✅ · usuarios?rol=tecnico ✅ · citas filtro ✅ (+400 estado inválido) · aprobar ✅ (409 en re-aprobar) · rechazar ✅ · convertir ✅ (`ORD-2026-0003`) · ordenes/vehiculo ✅ · ordenes/tecnico ✅ · `total:-1` → 400 (fix reviewer).
- Adjuntos Cloudinary completos (frente F2 anterior): 4 endpoints, límites 5MB, taxonomía `pits360/...`, IDOR de carpetas cerrado.
- `@JsonIgnore` en `passwordHash` (nunca sale en `GET /usuarios` ni `me`).

### App Android
- **Todas las pantallas principales leen de la API real** (retrofit + cache Room): Home, Garaje, DetalleVehiculo, Directorio, DetalleTaller, Reserva 1-3, MisOrdenes, DetalleOtCliente, PerfilCliente, TecnicoOrdenes, TecnicoDetalleOt, TecnicoPerfil, DashboardAdmin, Solicitudes (con **aprobar/rechazar reales**), OrdenesAdmin, DetalleOtAdmin (lecturas reales; writes "Próximamente"), Catalogo, Configuracion.
- **Bugs UX corregidos (17-10, verificado en emulador)**: mensaje real del backend en errores de login/registro (`errorBody` parseado) · `autofillHints` en los 7 inputs de auth · **splash 5 s** (+3 s) · **foto real del vehículo** en Garaje y Detalle (`GET adjuntos/vehiculo/{id}` + cache) · **selector de color** del vehículo con check móvil + persistencia local · **safe area** (topbar bajo status bar, bottom nav completa, scroll con teclado/IME) · **toggle dark/light en el drawer** con persistencia (`theme_mode`).
- **E2E verificado en `Pixel_10_Pro_XL`**: login real → Home → Garaje (5 vehículos con foto real) → DetalleVehiculo → Directorio → Agendar → Reserva 1-3 → **cita creada por POST** → Perfil (TokenStore) · técnico: ordenes reales + detalle · admin: dashboard KPIs/citas reales + Solicitudes + aprobar (Aprobadas 4→5) + OrdenesAdmin `ORD-2026-*`.
- Bugs corregidos en el E2E: crash Room nullable (`OrdenEntity`+`AppDatabase` v3), callbacks de IO-thread en 4 repos (Handler main + try/catch), garaje 2/5 (NestedScrollView), reserva sin taller (taller por defecto), test de adjuntos incompatible con Boot 4.
- Splash→Login sin retorno (NavOptions) · logout limpia JWT (3 puntos) · logo pixel-perfect desde Figma.

---

## 4. Decisiones y limitaciones conocidas (documentadas)

1. **Roles (RBAC):** ADR-6 del proyecto = solo autenticación; los endpoints documentan rol intencionado pero no se fuerza `403`. El reviewer lo señaló; es alcance conocido, no regresión.
2. **Wizard de reserva:** asigna el **primer taller** por defecto (shortcut documentado en código); no hay UI de elegir taller.
3. **Writes admin:** cobro/pausar/asignar técnico/catálogo/configuración → Snackbar "Próximamente" (endpoints listos; UI de forms no incluida — YAGNI acordado).
4. **4 tests 401 de adjuntos** omitidos (Boot 4.1.1 no tiene el slice `@WebMvcTest`); cubiertos por el smoke real.
5. **`Base_URL` dual:** emulador `10.0.2.2`, móvil `192.168.0.100` (IP fija LAN; cambiar si el PC cambia de red).
6. **Seed demo** con password `pits360` hardcodeada (perfil dev; no tocar sin decisión).
7. **Commit/push: los hace siempre el usuario.** Nada se ha commiteado desde el asistente.
8. **ADR-6 (roles solo documentados) YA NO vigente:** la API fuerza `@PreAuthorize` en 30+ endpoints.

---

## 5. Pendientes menores (opcionales, no bloquean)

1. **Probar en el móvil físico con teclado físico real** (el emulador validó el IME; el S24 está conectado por ADB).
2. Motion P1 del anexo C §4: animación pressed en botones y bottom-sheet de pago.
3. Altos de botón 40dp exactos en algunos layouts (anexo C punch list P1).
4. Iconos del kit ausentes (83, prioridad P2) y sombras/elevaciones P2.
5. Decidir sobre los archivos sueltos en raíz de la app: 26 screenshots únicos de QA y `Pits360.zip` (¿entregable?).
6. Rotación de las claves Cloudinary antiguas + interruptor PDF/ZIP en Cloudinary (acciones del usuario).
7. Roles RBAC (ADR-6: fuera de alcance salvo que el tribunal lo exija).

---

## 6. Cómo levantar el entorno

```powershell
# API (desde DAM235-PROYECTO-API). Necesita el .env con Neon, JWT y Cloudinary.
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"; .\mvnw.cmd spring-boot:run    # http://localhost:8080/api

# App (desde DAM235-PROYECTO)
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"; .\gradlew.bat assembleDebug
adb -s emulator-5554 install -r app\build\outputs\apk\debug\app-debug.apk
```

Trucos de esta máquina:
- `curl` contra `localhost` **necesita `--noproxy "*"`**; en PowerShell usar `Invoke-RestMethod` (el quoting de curl rompe JSON).
- Para ver quién ocupa el 8080: `netstat -ano | findstr ":8080"` (`Get-NetTCPConnection` no lo lista).
- La app tiene `HttpLoggingInterceptor BODY`: `adb logcat -s okhttp.OkHttpClient` muestra el tráfico real.
- Crashing check: `adb logcat -d -b crash | findstr pits360`.

## 7. Datos de prueba

- Usuarios demo (password `Usuario2026$`): `cliente@pits360.com`, `tecnico@pits360.com` (`22222222-2222-...`), `admin@pits360.com` (login por campo **`email`**). La password la define `DataSeeder` (ya NO se re-fuerza en cada arranque desde el fix del 21-11; el valor vigente está en el código del seeder, no en este doc).
- Vehículo seed: `cccccccc-cccc-cccc-cccc-ccccccccccc1` · Taller: `aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1` · Orden: `dddddddd-dddd-dddd-dddd-dddddddddd01`.
- Cloudinary: cloud `djqtf9mwo`, plan Free. Credenciales en `DAM235-PROYECTO-API\.env` (gitignored).

## 8. Cómo continuar en una sesión nueva

1. Lee este archivo y el plan de cierre (sección log).
2. Verifica el estado base: `.\gradlew.bat test` (app) + `.\mvnw.cmd test` (API).
3. Si retomas: los pendientes menores de §5 y la revisión del reviewer (roles/ADR-6 si el tribunal lo exige) son los siguientes candidatos.
4. Recuerda: commit/push los hace el usuario; los archivos de `docs/plans/` no se commitean.

## 9. Ajustes 21-11-2026 (auditoría QA + fixes P0)

- **Auditoría completa** (6 fases, estática + E2E en emulador + Neon): `docs/audits/21-11-2026-auditoria-qa-pits360.md`. Plan de ajustes: `docs/plans/21-11-2026-plan-ajustes-p0-pits360.md`.
- **API** (`mvnw test` 210/210): `forgot-password` ya NO devuelve clave temporal ni enumera correos (siempre 200 genérico); nuevo `POST /usuarios/{id}/reset-password` (solo admin, canal legítimo mientras no hay mailer); IDOR de `/adjuntos` cerrado (dueño del vehículo/orden, técnico asignado o admin; categorías `ADMIN_*` solo admin); `PUT /usuarios/{id}` acepta `rol` validado → **promover admin ya es posible** (primer admin por seed); crear técnico sigue siendo `POST /usuarios/tecnicos` con `tallerId` obligatorio.
- **App** (`assembleDebug` + `test` 36/36): "Recordar usuario" guarda SOLO email (password purgada de prefs en Login y PerfilCliente); forgot-password muestra el mensaje genérico del backend (Snackbar); 7 tokens night nuevos (chips/textos legibles en dark); skeleton `@color/bg_subtle`; wizard sin `$30/$15` ficticios y con duración real `~%d min`; "Cobertura activa para tus vehículos".
- **Higiene**: `api-key-maps` borrado del repo (clave en `local.properties`, `.gitignore`); **pendiente del usuario: rotar la clave Maps en Google Cloud**.
- **Cuenta de prueba** creada en Neon: `tec.qa@pits360.com` (técnico, `tallerId` aaaa…aaa1; su password quedó rotada por las pruebas de reset — usar `POST /usuarios/{id}/reset-password` como admin para obtener una nueva).
- **Verificado en vivo (smoke)**: 403 cruzados, forgot genérico, PUT rol promover/revertir, reset-password loguea, email recordado + password vacía, pull limpio 8 vehículos.
