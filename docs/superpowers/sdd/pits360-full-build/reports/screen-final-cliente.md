# Screen Final Verification — CLIENTE + AUTH (Pits360, com.dramos.pits360)

**Date:** 2026-10-03
**Device:** emulator-5554, 3x density, 1344x2992
**App:** debug APK, wave B (content-fix) build — REVIEW ONLY, no project code modified
**Account:** `cliente@test.com` / `123456`
**Blueprints (read-only):** `pits360-v2-space/figma/html/screens/01-auth/{splash,a1-login,a2-registro}.html`,
`.../02-cliente/{c1..c10, c7a..c7c}.html`
**Prior reports:** `screen-verify-1.md` (a1–a4, c1–c4), `screen-verify-2.md` (c5–c10)

Screenshots + `uiautomator` dumps: `C:\Users\david\AppData\Local\Temp\opencode\`
(prefix `fin_*.png` / `ui_*.xml`).

**No crashes anywhere in this pass** — `adb logcat -d -b crash` empty, no `FATAL EXCEPTION` in the
main buffer, `pidof com.dramos.pits360` alive at end of run (pid 32251).

---

## Re-test of previously-FAILED items

### A1 Splash — **FAIL** (1 of 4 checks)

`fin_a1_splash_a.png`, `fin_a1_sp2.png` (OS launch surface) · `burst3.png` (splash fragment) ·
`burst1.png`, `fin_a1_t2.png` (launcher / pre-fragment)

Splash **fragment** is blueprint-correct (regression of wave-1 PASS, still good):

| `splash.html` section | Rendered |
|---|---|
| `logoHallo` 145x145 1px ring + 4 accent dots at N/S/E/W | ✅ ring + 4 cardinal dots |
| Logo 64x64 radius 16, `action-primary` fill, white glyph | ✅ |
| `LogoBadge` 19x19 `--color/text/primary`, bottom-right overlap | ✅ dark badge + sparkle |
| `LogoName` two-tone 36/800 `Pits` + `360` | ✅ |
| `Frame` lemma + two 16x1 side rules | ✅ `Gestión Integral Automotriz` |
| `Bottom` → Track 192x4, determinate orange fill | ✅ ~50% |
| 6x6 success dot + `Sincronizando operaciones...` | ✅ |
| `EnterpriseBadge` `✓ PITS360 ENTERPRISE v3.4` | ✅ |

**Still failing: the system launch flash is NOT suppressed.** Cold start shows the **stock green
Android robot** on a pale background — captured at **1.7 s** (`burst1.png`/`fin_a1_splash_a.png`)
and still at **3.0 s** (`burst2.png`). The Pits360 splash fragment does not appear until ~4.7 s
(`burst3.png`). The requirement "system splash should show Pits360 logo, not green robot" is unmet.

Root cause (read-only inspection, no changes made):

- `app/src/main/res/values/themes.xml:3` — `Theme.Pits360` parents `Theme.Material3.DayNight.NoActionBar`.
- `themes.xml:15-17` declares `windowSplashScreenBackground` / `windowSplashScreenAnimatedIcon`
  (`@drawable/ic_logo_glyph`) / `windowSplashScreenIconBackgroundColor` — these are the **androidx
  core-splashscreen** attribute names, which are only resolved when the theme parents
  `Theme.SplashScreen`. With a Material3 parent they are inert. (The platform attributes are
  `android:windowSplashScreen*`, API 31+.)
- `androidx.core:core-splashscreen:1.0.1` **is** in `libs.versions.toml` and
  `implementation(libs.core.splashscreen)` **is** in `app/build.gradle.kts` — but there is no
  `Theme.SplashScreen` parent, no `values-v31/themes.xml`, and no `installSplashScreen()` call.
- `@mipmap/ic_launcher` is still the Android Studio default green-robot adaptive icon
  (`ic_launcher_background` green + robot foreground), so the OS fallback is the robot.

Fix shape: launch theme `parent="Theme.SplashScreen"` on `MainActivity` + `installSplashScreen()` +
`postSplashScreenTheme`, **or** simply move the three items into `values-v31/themes.xml` with the
`android:` prefix, **or** re-skin `@mipmap/ic_launcher` to the Pits360 mark.

---

### A2 Login — **PASS** ✅ FIXED

`fin_a2_login.png` · `ui_a2_login.xml`

- **19x19 logo badge now present** — dark circle + white sparkle over the bottom-right of the orange
  logo square, matching A1/A3. (Wave 1 delta closed.)
- Two-tone wordmark `Pits` (dark, `[483,555][674,700]`) + `360` (orange, `[674,555][860,700]`) intact.
- Lemma `GESTIÓN INTEGRAL AUTOMOTRIZ` intact.
- All fields/copy unchanged and verbatim: `Correo`, `Contranseña` (typo preserved), `¿Olvidaste tu
  contraseña?`, `Ingresar` + check, `¿No tienes cuenta? Regístrate`, `Modo offline disponible`.
- Ids `et_email`, `et_password`, `btn_login`, `link_registro`, `link_forgot` all present.

---

### A3 Registro — **PASS** ✅ FIXED

`fin_a3_registro.png`, `fin_a3_backtest.png` · `ui_a3_registro.xml`, `ui_a3_backtest.xml`

1. **Back arrow VISIBLE and FUNCTIONAL.** `uiautomator` now reports a lead
   `[Volver]` **ImageButton** at `[0,159][168,303]` inside `top_app_bar` (was a self-closing
   zero-child ViewGroup). `input tap 84 231` → dump shows `Iniciar Sesion` + `et_email`/`et_password`,
   i.e. the screen really navigated back to login. Navigation dead-end closed.
2. **Head centered.** `Crear cuenta` bounds `[524,771][819,836]` → centre x = 671.5 (screen centre 672).
   Subtitle `[286,848][1057,889]` → centre x = 671.5. Both `CENTER/CENTER`, per `a2-registro.html` node 56:238.
3. **Subtitle type scale.** Row height 41 px vs the title's 65 px, and it renders muted/500 —
   sitting under the 16/700 title instead of competing with it.
4. Branding, all 5 fields, `cb_terms`, `Registrarme`, `¿Ya tienes cuenta? Inicia sesión` and the
   `Diseñado para Operaciones de Taller` card all present.

**Remaining (accepted, was flagged in wave 1):** A3-Registro still renders Light; it is the only
screen in the whole Figma set with `data-dark-truth="Dark"`. App-wide Light-only decision.

---

### C3 Detalle vehículo — **PASS** ✅ FIXED

`fin_c3_detalle.png`, `fin_c3_b.png` · `ui_c3_detalle.xml`, `ui_c3_b.xml`

1. **Gap restored.** `Último registro:` ends at x = 358, `Hoy, 08:30 AM` starts at x = 370 →
   **12 px (4 dp) gap**, and the screenshot shows visible separation. Blueprint 416:2877 two-span gap.
2. **FAB renders the FULL `Actualizar`.** `btn_actualizar` bounds `[951,1324][1248,1408]`, and the
   rendered pill reads `✎ Actualizar` in full — no `Actual`, no ellipsis.
3. **VIN masked:** `tv_vin` = `8AJHA8CD3N019****` (verbatim blueprint).
4. **BottomNav `Garaje` active** (`c2_garaje` `selected="true"`, `navigation_bar_item_large_label_view`).
5. Back arrow `←` renders and works; `TabRow` `Información` / `Historial OT (4)` / `Alertas •`;
   `72,450 km`; `MANTENIMIENTO PRÓXIMO` + `en ~500 km`; `Ficha Técnica` + `Verificada por Pits360`;
   `Agendar` + `Descargar ficha técnica PDF` all present.

---

### C4 Añadir vehículo — **PASS** ✅ FIXED

`fin_c4_anadir.png`, `fin_c4_b.png` · `ui_c4_anadir.xml`, `ui_c4_b.xml`

1. **`Año de fabricación *` is full-width and NOT truncated.** `et_anio` bounds
   `[60,1695][1284,1839]` = **1224 px wide** (same as `et_placa`/`et_modelo`, which now also sit
   full-width). The rendered label reads `Año de fabricación *` — the old `Año de fa...` is gone.
   The half-width second column from `fragment_añadir_vehiculo` is gone too.
2. **Color field** — `Color del vehículo` + `(Opcional)` + 5 swatches, orange selected with a check.
3. **Recordatorios switch** — `Activar recordatorios automáticos de mantenimiento`, ON, with the
   full explanatory copy `Pits360 te notificará preventivamente según el kilometraje y los
   intervalos del fabricante.`
4. **No crash** on entry from the Garaje FAB; crash buffer empty.
5. `FOTO DEL VEHÍCULO` + upload field, `Tipo de combustible *` 2x2 grid with `Gasolina` selected,
   `Guardar`/`Descartar` dock, `Garaje` active — all still good.

---

### C7b Reserva paso 2 — **PASS** (enumerated items) — 1 new defect found

`fin_c7b.png`, `fin_c7b_d1`… · `ui_c7b.xml`, `ui_c7b_d1.xml`, `ui_c7b_d3.xml`

All items called out by the brief now pass:

| Brief check | Result |
|---|---|
| Visible slot selection (strong selected fill) | ✅ `10:30 AM` `selected="true"`, renders **solid orange pill + white `check` glyph** (was pale grey, `selected="false"`) |
| `11:00 AM` = `Lleno` | ✅ `tv_estado` = `Lleno` |
| Weekday header | ✅ `L M M J V S D` (`c7b` grid header row) |
| Month chevrons | ✅ `btn_mes_anterior [Mes anterior]` + `btn_mes_siguiente [Mes siguiente]` |
| `Fecha seleccionada:` label | ✅ `Fecha seleccionada: Sábado 3 de Octubre` |
| Selected-vehicle summary card | ✅ `Toyota Hilux 2022` / `ABC-123` / `Cambio de Aceite Sintético y Filtro` / `$45.00` · `~45 min` + `Cambiar` |

Plus: `Paso 2 de 3` + step names + `Taller Central Pits360`, footer `TOTAL ESTIMADO $45.00 IVA inc.` + `Siguiente`.

**NEW DEFECT — weekday header and day grid are off by one column.**
October 2026: 1 Oct is a **Thursday**, so day 1 belongs under `J` (Jueves). The app renders the
whole grid one column to the right — `1` sits under `V` (Viernes), `2` under `S`, and the selected
`3` under **`D` (Domingo)**, a day the workshop is closed (`c6-detalle-taller.html`: `Domingos Cerrado`).
Proof: tapping the cell under the `V` column (`x ≈ 822`) yields `Fecha seleccionada: Jueves 1 de
Octubre` (`ui_c7b_d1.xml`). So the label formatter is now correct while the grid placement is wrong,
which makes the screen self-contradictory. `c7b-reserva-paso2.html` gets this right (its first row
is `30`(grey) `1 2 3 4 5 6` under a `L M M J V S D` header for *Octubre 2024*, 1 Oct = Tuesday).

Root cause (`app/src/main/java/com/dramos/pits360/ui/cliente/ReservaPaso2Fragment.java:116`):

```java
int primerDiaSemana = cal.get(Calendar.DAY_OF_WEEK) - 1;
```

`Calendar.DAY_OF_WEEK` is 1 = **Sunday** … 7 = Saturday, so Thursday → `5 - 1 = 4` leading blanks
instead of 3. Everything shifts +1. Fix: `cal.setFirstDayOfWeek(Calendar.MONDAY)` before the read,
or `(cal.get(Calendar.DAY_OF_WEEK) + 5) % 7`.

**Secondary:** the leading greyed out-of-month cell (blueprint `30`) is not rendered — the first
row starts straight at day `1`.

---

### C7c Reserva paso 3 — **PASS** — 1 new defect found

`fin_c7c.png`, `fin_c7c_scroll.png`, `ui_c7c.xml`, `ui_c7c_scroll.xml`, `ui_snack.xml`

All previously-missing blocks are present:

| Blueprint node | Rendered |
|---|---|
| Dock `TOTAL ESTIMADO $45.00` + `IVA inc.` + `Confirmar Reserva` | ✅ `tv_total_dock $45.00`, `IVA inc.`, `btn_confirmar` |
| 416:3401 / 416:3404 garantía footnotes | ✅ `Garantía Pits360: 90 días o 5,000 km en repuestos y mano de obra.` + `Pagas directamente en el taller al retirar tu auto tras la conformidad.` |
| 416:3373 `Desglose de Costos Transparentes` | ✅ `ESTIMACIÓN REAL`, `Aceite sintético 5W-30 (4 cuartos) y filtro $30.00`, `Mano de obra especializada y chequeo multipunto $15.00`, `Impuestos aplicables (IVA 13%) Incluido`, `Total a pagar en taller $45.00 USD`, `Sin cobros en línea` — **$30.00 + $15.00 = $45.00** ✅ |
| 416:3407 notes field | ✅ `Notas adicionales para el mecánico (opcional)`, subtitle, `et_notas` placeholder `Indica ruidos extraños, detalles específicos o solicitudes para el equipo técnico...`, `Máx. 250 caracteres`, `Inspección visual incluida` |
| 416:3419 `Acepto la política de cancelación` | ✅ `cb_cancelacion` `[90,2317][162,2389]` + title + `Cancelación o reprogramación gratuita hasta 2 horas antes de la hora fijada para la cita.` |
| **Date coherence** | ✅ Selected October day ↔ summary: `Sáb 3 Oct · 10:30 AM` matches `Fecha seleccionada: Sábado 3 de Octubre`. **No `Sep`.** Wave-1 date bug closed. |

**Confirm flow:** `Confirmar Reserva` → snackbar `Cita confirmada con exito` → navigates to
C1 Home (`ui_snack.xml`: `snackbar_text` + `Bienvenido` + `c1_home selected="true"`).

**NEW DEFECT — the confirmation step intermittently shows `$0.00` and can be confirmed at $0.00.**
Reproduced 1 of 3 runs (`fin_c7c_snack2.png`): `Servicio` fell back to the raw `Cambio de aceite`
instead of the blueprint name, and **both** `Total a pagar en taller $0.00` and `TOTAL ESTIMADO
$0.00 IVA inc.` rendered — while the `Desglose` line items still showed `$30.00`/`$15.00`. The
screen then accepted the tap and "confirmed" a zero-priced reservation. Two slower runs produced
the correct `$45.00` throughout.

Root cause — the service list (and therefore the default selection) is registered in an **async
repository callback**, so a fast Siguiente → Siguiente reaches paso 3 before the ViewModel has it
(`app/src/main/java/com/dramos/pits360/ui/cliente/ReservaPaso1Fragment.java:100-111`):

```java
public void onSuccess(List<Servicio> servicios) {
    for (Servicio s : servicios) addServicioCard(s);
    if (!servicios.isEmpty()) {
        viewModel.toggleServicio(servicios.get(0));   // <- only here is the VM populated
        ...
    }
}
```

and `ReservaPaso3Fragment.java:49-64` has no fallback and **no guard**:

```java
if (!viewModel.getSelectedServicios().isEmpty()) { ...tvServicio... }   // else keeps the XML default
String total = String.format("$%.2f", viewModel.getTotal());            // 0.00 when empty
```

`btnConfirmar` has no `total > 0` check. Fix: block `Siguiente` until the service list has loaded,
or make the C7a default selection commit synchronously, and refuse to confirm on a zero total.

---

### C7 step navigator (all 3 steps) — **PASS** ✅ FIXED

`ui_c7a.xml`, `ui_c7b.xml`, `ui_c7c.xml`

Verified on **all three** steps:

- `Paso 1 de 3` / `Paso 2 de 3` / `Paso 3 de 3` at `[1095,339][1284,388]`.
- Step names verbatim: `1. Vehículo y Servicio`, `2. Fecha y Horario`, `3. Confirmación`.
- Workshop name `Taller Central Pits360` at `[156,339][508,388]` on every step, with a `build` glyph.
- Active-segment styling advances correctly (p1 → p2 → p3; completed segments turn dark).

---

### C8 Mis órdenes — **PASS** ✅ FIXED

`fin_c8_todas.png`, `fin_c8_proceso.png`, `fin_c8_fin.png` · `ui_c8_todas.xml`, `ui_c8_proceso.xml`, `ui_c8_recibido.xml`, `ui_c8_fin.xml`

1. **3 cards `OT-4892` / `OT-4877` / `OT-4801`, in that order, no duplicates.** The legacy
   `ORD-00x` schema is gone. Plates now `ABC-123` / `XYZ-789` / `ABC-123`.
2. Per-card blueprint furniture present: service name, `iv_chevron` on **all three** cards,
   `Avance del servicio` / `65% completado` + `pb_avance` track on OT-4892,
   `• Estimado entrega: 11:45 AM`, `• Vehículo recepcionado para turno`,
   `• Inspección final aprobada • Garantía 90 días`.
3. **Tabs filter correctly** (verified by tap + dump):

| Tab | Cards shown |
|---|---|
| `Todas (4)` | OT-4892, OT-4877, OT-4801 |
| `En Proceso (1)` | OT-4892 |
| `Recibido (1)` | OT-4877 |
| `Finalizado (2)` | OT-4801 |

4. Header card `3 órdenes registradas` / `1 activa en taller hoy` + `Agendar` ✅; bell ✅;
   back arrow ✅; `Citas` tab active ✅.
5. FAB `+ Nueva Cita` (matches `c8-fab-mas` `+` + `c8-fab-txt`) ✅;
   Ayuda card `¿Dudas con tu orden?` / `Habla directo con tu asesor de servicio` + `Contactar` ✅.

**Delta (non-blocking):** the tab counters `(4)/(1)/(1)/(2)` are an app addition — the blueprint
tabs carry no counts (`Todas`, `En Proceso`, `Recibido`, `Finalizado`). As added they are
self-inconsistent: `Finalizado (2)` filters to a single card, and `Todas (4)` contradicts the
header's `3 órdenes registradas`.

---

### C9 Detalle OT — **PASS** ✅ FIXED

`fin_c9_detalle.png`, `fin_c9_mid.png`, `fin_c9_bot.png` · `ui_c9_detalle.xml`, `ui_c9_mid.xml`

1. **Totals math consistent:** `Subtotal neto $57.50` and `Total a pagar en taller $57.50` — same
   number, `$350.00` gone. `tv_total` = `$57.50`.
2. **Parts in `$` and summing correctly:** `Aceite Sintético 5W-30 (4 cuartos)` `$30.00` +
   `Filtro de Aceite Original` `$12.50` = `$42.50` = `Subtotal repuestos: $42.50` =
   `Repuestos originales (2 items) $42.50`. And `$42.50 + $15.00` (Mano de obra) = `$57.50`. ✅
   The old `S/ 120.00` / `S/ 45.00` soles mixing is gone; single currency throughout.
3. `IVA incluido · Sin costos ocultos` ✅.
4. `Notas del Técnico Asignado` + `RC Roberto Castellanos.` + body + `Evidencia fotográfica adjunta`
   / `1 foto de inspección subida (10:48 AM)` / `Ver` ✅; `Línea de Tiempo del Servicio`
   (`Ingreso`/`Diagnóstico`/`Reparación`/`Entrega` with `Completado`/`Completado`/`En curso`/`Pendiente`) ✅;
   Ayuda card ✅; `Citas` tab active ✅; `Garantía 90 días` badge on the parts card ✅.

**Remaining deltas vs `c9-detalle-ot.html` (data/layout, non-blocking for the totals scope):**

- Header lacks the `ORDEN DE TRABAJO` eyebrow and the chip reads `En progreso` here while C8 calls
  the same order `En Proceso` — internal inconsistency.
- Band is the legacy `Taller` / `Taller Central` / `Av. Principal 123` card instead of
  `Taller Central Pits360` + `Bahía 04`.
- Missing `Inicio: 10:30 AM` / `Entrega est.: 11:45 AM`, the determinate track and
  `Progreso estimado 65% completado`; a raw ISO `2026-09-15` is shown where C8 shows
  `Hoy, 10:30 AM`.
- Timeline steps are named `Ingreso` (blueprint `Recibido`) and carry no per-step timestamps/descriptions;
  the `En tiempo` pill is absent.

---

### C10 Perfil — **PASS** ✅ FIXED

`fin_c10_perfil.png`, `fin_c10_mid.png`, `fin_c10_bot.png` · `ui_c10_perfil.xml`, `ui_c10_mid.xml`

1. **Switch titles verbatim (4/4):**
   `Alertas de mantenimiento preventivo`, `Recordatorios de citas y turnos`,
   `Notificaciones de estado de OT en taller`, `Promociones y ofertas de repuestos` —
   all match `c10-sw-tit` exactly, subtitles verbatim too.
2. **`Cerrar Sesión`** — `btn_cerrar_sesion` text is `Cerrar Sesión` (capital `S`), matching
   `c10-perfil.html:579`.
3. **Settings icon trail** — `action_configuracion_perfil` `[Configuración]` (gear, not the bell) at
   `[1200,159][1344,303]`; back arrow lead present.
4. `Seguridad` card (`Centro de Ayuda y Preguntas frecuentes`, `Términos y Privacidad`) ✅ — this
   header **does** exist in the blueprint (node 416:3683); wave 1's claim that it did not was wrong.
5. Wave-1 data deltas also closed: `Ciudad / Zona` = `San Salvador, El Salvador`;
   Amarok plate `XYZ-789`. `Datos personales` `Correo electrónico` = `carlos.mendez@ejemplo.com`
   is the **blueprint** value (line 450) while the hero shows `carlos.mendez@ues.edu.sv`
   (line 396) — both verbatim, intentional Figma inconsistency.
6. Hero `CM` / `Carlos Méndez` / `Activo`, stats `Visitas 14` / `Puntos Pits 1,450` /
   `Garantías 2 Activas`, `Mis Vehículos` + `2 registrados`, `Agregar Tecnico`,
   footer `Pits360 v2.4 · Gestión Automotriz` — all still present.

---

### C6 Detalle taller — **PASS** ✅ FIXED

`fin_c6_detalle.png`, `fin_c6_bot.png` · `ui_c6_detalle.xml`, `ui_c6_bot.xml`

1. **Barrel glyph on all service rows** — `iv_servicio` present on all 4 rows
   (`[84,1875]`, `[84,2038]`, `[84,2398]`, `[84,2561]`), rendering as the orange oil glyph.
2. **Chevron on the Express rows** — `iv_servicio_chevron` on exactly the 2 `SERVICIOS EXPRESS`
   rows (`[1188,1872][1260,1944]`, `[1188,2035][1260,2107]`), absent from the `DIAGNÓSTICO` rows,
   matching the blueprint.
3. **Group pills** — `Sin esperas` on the `SERVICIOS EXPRESS (PRECIO FIJO)` header,
   `Scanner Pro` on the `DIAGNÓSTICO COMPUTARIZADO (ESTIMADO)` header.
4. Also closed: the Eléctrico row now reads `~40 min · Alternador/Arranque` (was `Scanner Pro`),
   and the third service is `Diagnóstico de Motor OBD-II`.
5. Regression-safe: `1/8 Fotos`, `Disponible Hoy`, hero + trust row, `Servicios y Tarifas`,
   `Horarios de Atención`, `Ubicación` + Maps/Waze, WhatsApp card, `Agendar Cita` +
   `Cancelación gratuita hasta 2h antes`, `Talleres` tab active.

---

## Regression spot-check (previously PASS — still PASS)

| Screen | Verdict | Evidence |
|---|---|---|
| **C1 Home** | **PASS** | `fin_c1_home.png`, `fin_c1_bell.png`, `ui_c1_bell.xml`. `dehaze` lead, `Bienvenido`, `action_notificaciones`, sync line `Modo online sincronizado` / `Act: Hoy, 08:45 AM`, hero `Atención preventiva` / `Tu Toyota Hilux necesita cambio de aceite en ~500 km` / `72,450 km actuales · Estimado: 12 días` / determinate track / `Taller sugerido: Central Norte` + `Agendar`, 4 `Accesos Rápidos`, `Mis citas activas (1)` + appointment card + `Detalles`, `Inicio` tab active. **Bell** → snackbar `Sin notificaciones` ✅ |
| **C2 Garaje** | **PASS** | `fin_c2_garaje.png`, `ui_c2_garaje.xml`. `ALERTA PREVENTIVA` card, `Activos (2)`/`Historial` + `Filtros`, both cards with real `iv_foto` images, `DIESEL` chips, **plates `ABC-123` and `XYZ-789`** ✅, **`72,450 km` on BOTH** ✅ (matches blueprint; wave-1's `45,120 km` divergence is now gone), `95% (Crítico)` amber bar, `+ Añadir Vehiculo` FAB, `Garaje` tab active |
| **C2 → C3 row tap** | **PASS** | `Tap 231 857` on the Hilux card header → `DetalleVehiculoFragment` (`Garaje` title, `72,450 km`, `ABC-123`) ✅ |
| **C5 Directorio** | **PASS** | `fin_c5_directorio.png`, `ui_c5_directorio.xml`. `Buscar Taller` + bell, `Buscar por nombre o zona...`, chips `San Salvador` / `Todos` / `Mecánica General`, `Talleres certificados cerca de ti` / `Con disponibilidad para hoy` / `3 disponibles`, 3 full cards (`Abierto ahora`, `Certificado Pits360`, `Taller Central Pits360`, address, `4.9 (128)` `1.2 km` `~8 min`, `Agendar` + compass), `Talleres` tab active |
| **C7a paso 1** | **PASS** | `ui_c7a.xml`. Hilux **preselected** (`sel=true`), service **preselected** (`Cambio de aceite` `sel=true`), `+ Añadir otro vehículo` single plus, garantía footnote, `TOTAL ESTIMADO $45.00 IVA inc.` + `Siguiente`, plates `ABC-123`/`XYZ-789` ✅ |

---

# totals: 14 pass / 1 fail

| Screen | Verdict |
|---|---|
| A1 Splash | **FAIL** — splash fragment correct, but the OS launch flash still shows the green robot |
| A2 Login | PASS ✅ (badge fixed) |
| A3 Registro | PASS ✅ (back arrow fixed) |
| C1 Home | PASS (regression OK) |
| C2 Garaje | PASS (regression OK) |
| C3 Detalle vehículo | PASS ✅ |
| C4 Añadir vehículo | PASS ✅ |
| C5 Directorio | PASS (regression OK) |
| C6 Detalle taller | PASS ✅ |
| C7a Paso 1 | PASS (regression OK) |
| C7b Paso 2 | PASS ✅ (1 new defect) |
| C7c Paso 3 | PASS ✅ (1 new defect) |
| C7 navigator | PASS ✅ |
| C8 Mis órdenes | PASS ✅ |
| C9 Detalle OT | PASS ✅ |
| C10 Perfil | PASS ✅ |

## Remaining issues (prioritized)

1. **A1 — OS launch surface is unbranded (~3 s of green robot on every cold start).**
   `Theme.Pits360` parents `Theme.Material3.DayNight.NoActionBar`, so the `windowSplashScreen*`
   items in `res/values/themes.xml:15-17` are inert (they need `Theme.SplashScreen`, or the
   `android:`-prefixed API 31+ names), and `@mipmap/ic_launcher` is still the AS default robot.
   `core-splashscreen:1.0.1` is already a dependency — only the theme wiring is missing.
   **Only blocking item of this pass.**
2. **C7b — calendar grid is one column off** (`ReservaPaso2Fragment.java:116`,
   `DAY_OF_WEEK - 1` assumes Monday=0). The selected day lands under the wrong weekday header
   (Oct 3 2026 renders under `D`/Domingo while the label says `Sábado`), and day cells contradict
   the `L M M J V S D` header. Also the leading greyed out-of-month cell is not rendered.
3. **C7c — the confirmation step can show `$0.00` and can be confirmed at `$0.00`.**
   C7a's default service selection is only committed inside the async `onSuccess`
   (`ReservaPaso1Fragment.java:105-110`); a fast Siguiente → Siguiente reaches paso 3 with an empty
   `selectedServicios`, so `getTotal()` = 0 (`ReservaPaso3Fragment.java:49-64`) and `btnConfirmar`
   has no guard. Reproduced 1 of 3 runs.
4. **C9 header still on the legacy data model** — `Taller Central` / `Av. Principal 123` /
   `2026-09-15`, `En progreso` (vs C8's `En Proceso`), no `ORDEN DE TRABAJO` eyebrow, no
   `Inicio:`/`Entrega est.:`, no `Progreso estimado 65% completado` track, no per-timeline-step
   timestamps (step 1 named `Ingreso`, blueprint `Recibido`), no `En tiempo` pill.
5. **C7a service rows don't match the blueprint's service set** — app shows `Cambio de aceite`
   (`~60 min · $45.00`), `Alineación` (`~45 min · $35.00`), `Balanceo` (`~30 min · $25.00`);
   blueprint is `Cambio de Aceite Sintético y Filtro` `$45.00`, `Alineación y Balanceo Láser`
   `$30.00`, `Diagnóstico de Motor OBD-II` `$25.00`. The step-2/3 summaries do translate the
   names (`ReservaViewModel.nombreBlueprint`) but the card list does not, and the `$35.00` price
   has no blueprint source. Also missing on the rows: the `Precio fijo` / `Scanner Pro` pills, the
   desc lines (`Incluye revisión multipunto de 21 pasos`, `Calibración computarizada 4 ruedas`)
   and the `radio_button_checked`/`unchecked` glyphs.
6. **C8 tab counters are an app addition and self-inconsistent** — `Finalizado (2)` filters to one
   card and `Todas (4)` contradicts the header's `3 órdenes registradas`. The blueprint tabs carry
   no counts; simplest fix is to drop them.
7. **C5 TopAppBar is still missing the `search` icon** next to the bell (blueprint has it; the app
   only has the magnifier inside the `Buscar por nombre o zona...` field). Cosmetic.
8. **Decision needed, not a defect:** A3-Registro renders Light while Figma's only authored Dark
   screen is Dark (app-wide Light-only decision).