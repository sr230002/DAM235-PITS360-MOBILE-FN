# Screen Verification Wave 1 — Pits360 (a1–a4, c1–c4)

Device: emulator-5554, 1344x2992, density 3.5 (3x).
Build under test: installed debug APK, package `com.dramos.pits360`.
Blueprints (read-only): `pits360-v2-space/figma/html/screens/01-auth/{splash,a1-login,a2-registro}.html`,
`.../02-cliente/{c1-home,c2-garaje,c3-detalle-vehiculo,c4-anadir-vehiculo}.html`.
No crashes observed at any point (`logcat -d | Select-String FATAL` empty across all traversals).

Screenshot legend: all captures in `%TEMP%` (`C:\Users\david\AppData\Local\Temp\`).

---

## A1 Splash — PASS

Screenshot: `%TEMP%\sv1_3.png` (OS pre-splash: `%TEMP%\sv1_1.png`)

Blueprint match confirmed for every section of `splash.html`:

| Blueprint section | Rendered |
|---|---|
| `logoHallo` 145x145, 1px ring `--color/border/action-ghost` | ring present |
| 4 accent dots at N/S/E/W (`action-primary`) | 4 dots present, cardinal positions correct |
| Logo 64x64 radius 16, `action-primary` fill + white glyph | orange rounded square + white glyph |
| Logo Badge 19x19, `--color/text/primary` fill | dark badge with sparkle, bottom-right overlap |
| `LogoName` two-tone 36/800 `Pits` (text-primary) + `360` (action-primary) | exact two-tone split |
| `Frame` lemma + two 16x1 side rules | `Gestión Integral Automotriz` + side rules |
| `Bottom` → Track 192x4 radius 2 with 96x2 fill | determinate orange fill at ~50% |
| 6x6 `--color/status/success` dot + `Sincronizando operaciones...` | green dot + verbatim copy |
| `EnterpriseBadge` `✓ PITS360 ENTERPRISE v3.4` | present |
| 128x4 home indicator | present |

Non-blocking deltas:

1. **Vertical distribution** — blueprint root is `SPACE_BETWEEN` across 844px, so the `Bottom`
   group is pinned to the lower third. The build centers the whole column, leaving the bottom
   block floating mid-screen with ~700px of dead space below. Accepted: splash was deliberately
   simplified in the prior wave.
2. **`EnterpriseBadge` version token** — blueprint styles `v3.4` in `--color/text/muted` at 500 and
   the name in `--color/text/primary`; the build renders both at the same weight/colour.
3. **Pre-fragment launch surface** — before `SplashFragment` appears, the OS launch screen shows the
   stock green Android robot launcher icon on a pale background. The launch theme is not branded
   with the Pits360 logo, so the first ~1.4s of the app is unbranded. Out of the 8 screens but
   user-visible on every cold start.

---

## A2 Login — PASS

Screenshot: `%TEMP%\sv1_login.png` · dump: `%TEMP%\uiV1_login.xml`

Blueprint `a1-login.html` sections all present and copy verbatim:

- `Branding` — logo, two-tone `Pits360`, **`GESTIÓN INTEGRAL AUTOMOTRIZ`** (branding addition confirmed present).
- `Head` — `Iniciar Sesion` (no accent, as in Figma).
- `Content` — `Correo` (mail_shield icon), `Contranseña` (**typo preserved verbatim**; contrast with
  A2-Registro's correct `Contraseña` is intentional per blueprint), `¿Olvidaste tu contraseña?`,
  `Ingresar` + `check_circle`, `¿No tienes cuenta?  Regístrate`.
- `Footer` — `Modo offline disponible` pill + 128x4 indicator.
- Ids as expected: `et_email`, `et_password`, `btn_login`, `link_registro`, `link_forgot`.

Delta (cosmetic, non-blocking):

1. **Logo badge missing** — `Branding` in the blueprint carries the 19x19 dark Badge at (42,42) over
   the logo square. A1 Splash and A3 Registro both render it; A2 renders the bare square with the
   white glyph only. Inconsistent branding across the three auth screens.

---

## A3 Registro — FAIL

Screenshots: `%TEMP%\sv1_reg.png` · dumps: `%TEMP%\uiV1_reg.xml`, `uiV1_backtest.xml`

Content is blueprint-faithful: `TopAppBar` slot present, `Branding` (logo + badge + two-tone wordmark
+ lemma), `Head` (`Crear cuenta` / `Completa tus datos para registrar tu taller y comenzar`),
`Form` with all 5 fields (`Nombre completo`, `Correo electrónico`, `Teléfono celular`,
`Contraseña`, `Confirmar contraseña`), `Acepto los Términos de Servicio y la Política de Privacidad
de Pits360.`, `Registrarme` + `check_circle`, `¿Ya tienes cuenta?  Inicia sesión`, and the
`Diseñado para Operaciones de Taller` feature card with full body copy.

### Functional break — back arrow does not exist

`Componente TopAppBar` (`topbar` / `data-figma-node="388:2847"`) requires a lead
`arrow_back_ios_new` glyph.

- `uiautomator` reports `com.dramos.pits360:id/top_app_bar` `bounds="[0,159][1344,303]"` as a
  **self-closing node with zero children** — no navigation icon, no title.
- `input tap 100 230` (inside the bar, lead position): **no navigation**. Dump still shows
  Registro (`Iniciar Sesion` absent).
- Only `input keyevent 4` (system back) returns to login.

A user with no system-back affordance (gesture bar is present but the in-app back is the designed
path) has no way out of this screen except the system gesture. The stated expectation "top bar back
arrow works" is not met.

### Layout deltas

2. **`Head` alignment** — blueprint `Component: Head` (56:238) is `CENTER/CENTER`; the build
   left-aligns both `Crear cuenta` and its subtitle.
3. **`Head` subtitle type scale** — blueprint 10px/500/14; the build renders it at roughly 16px,
   visually competing with the 16px/700 title instead of sitting under it.
4. **Dark truth** — `a2-registro.html` is the only screen in the whole Figma set whose `data-dark-truth`
   is `Dark` (real designed dark, not token substitution). The build renders it in Light. Consistent
   with the app-wide Light-only decision, but it is a documented deviation from the one screen where
   the designer authored dark.

---

## A4 Role screen — N/A

`ui/role/RoleFragment.java` is a **routing-only fragment with no user-visible UI**:

```java
binding.bottomNav.setVisibility(View.GONE);
String rol = getArguments() != null ? getArguments().getString("rol", "cliente") : "cliente";
// popUpTo(splash, inclusive) limpia auth: evita que BACK vuelva al rol (bucle)
if ("tecnico".equals(rol)) ... navigate(R.id.tecnicoOrdenesFragment, null, opts);
else if ("admin".equals(rol)) ... navigate(R.id.dashboardAdminFragment, null, opts);
else ... navigate(R.id.homeFragment, null, opts);
```

It redirects in `onViewCreated`, so it is never rendered even for one frame — confirmed empirically:
after tapping `Ingresar` the next capture is already C1 Home. Callers: `LoginFragment.java:35`,
`RegistroFragment.java:34`.

**No blueprint exists** for a role screen — `01-auth/` contains exactly `splash.html`,
`a1-login.html`, `a2-registro.html`. Marked N/A: internal-only navigation router, out of the
blueprint set by design.

---

## C1 Home — PASS

Screenshots: `%TEMP%\sv1_home.png`, `sv1_home2.png`, `sv1_bell.png`

Blueprint `c1-home.html` matched section by section, all copy verbatim:

- `TopAppBar/Home` — `dehaze` lead, title `Bienvenido`, `notifications_unread` trail.
- Sync line — green dot + `Modo online sincronizado` + `Act: Hoy, 08:45 AM`.
- Hero (416:2678) — `Atención preventiva` chip (amber on subtle border), `Toyota Hilux 2022`,
  `Tu Toyota Hilux necesita cambio de aceite en ~500 km` wrapping to 2 lines,
  `72,450 km actuales · Estimado: 12 días`, determinate track at the Figma ratio,
  `Taller sugerido: Central Norte` + `Agendar` (button label, not the stale node name
  "Marcar Finalizado").
- `Accesos Rápidos` + `Gestión rápida` — all 4 cells: `Reservar cita`/`Mantenimiento y taller`,
  `Mis órdenes`/`Historial y presupuestos`, `Mi garaje`/`1 vehículo registrado`,
  `Buscar taller`/`Red de talleres oficiales`.
- `Mis citas activas` + counter `(1)` + `Ver todas`; Appointment card with
  `Taller Central Pits360`, `Av. Industrial 1420 · San Isidro`, `Confirmada`,
  `Servicio`/`Mantenimiento 10k`, `Fecha y hora`/`Mañana, 10:30 AM`, `Toyota Hilux ·` + `ABC-123`
  plate chip, `Detalles`.
- `Garantía PitsCare 360 activa` / `Cobertura hasta Dic 2025` band with chevron (verified on scroll).
- `BottomNav` `ActiveTab=Home` — 5 tabs, `Inicio` active with the `--color/action/subtle` pill.

Functional checks:

- **Bell** → snackbar `Sin notificaciones` (screenshot `sv1_bell.png`). PASS.
- **`btn_agendar`** → navigates to Directorio (`Buscar Taller` / `Talleres certificados cerca de ti`
  / `3 disponibles`). PASS — accesos and Agendar are functional.

---

## C2 Garaje — PASS

Screenshots: `%TEMP%\sv1_garaje.png`, `sv1_garaje2.png`

- `TopAppBar/Home` — `Garaje` + `notifications_unread` bell. PASS.
- `ALERTA PREVENTIVA` / `Próximo servicio: en 12 días` / `Toyota Hilux 2.8 TDI (Mantenimiento 75K)` + chevron.
- Segmented `Activos (2)` / `Historial` + `Filtros` (tune glyph).
- **Toyota Hilux** card: `2022` year chip, `ABC-123`, `2.8 TDI Double Cab 4x4 MT`, **real vehicle photo**,
  `DIESEL` chip top-right, `72,450 km` velo, `Cambio de aceite y filtro sugerido` + `~500 km`,
  `Ciclo actual: 9,500 / 10,000 km recomendados.`, `Uso del lubricante sintético` /
  `95% (Crítico)` amber bar, `Agendar` + `Ver ficha`.
- **Volkswagen Amarok** card: `2021`, `ABC-123`, `3.0 V6 Highline 4Motion Automática`, photo,
  `DIESEL`, `Estado óptimo — Todo al día` + `En norma`,
  `Próxima inspección mayor en ~5,000 km (Servicio 50K).`,
  `Progreso del intervalo actual` / `48% (Saludable)` green bar, `Historial` + `Gestionar`.
- `Auxilio Vial Pits360` / `Cobertura activa para ambos vehículos` / `Llamar`.
- FAB `+ Añadir Vehiculo` — **verbatim, tilde-less `Vehiculo` preserved** as the Figma node really reads.
- `BottomNav` `ActiveTab=Garaje` — `Garaje` active, and per blueprint the active pill uses
  `--color/status/warning-bg` here instead of `--color/action/subtle`. Matches.
- **Row tap → C3**: tapping the Hilux card header navigates to `DetalleVehiculoFragment`. PASS.

Delta (data, cosmetic):

1. **Amarok odometer** — build shows `45,120 km`; the blueprint reuses the Hilux value and reads
   `72,450 km` on *both* cards (Figma copy-paste). The build's per-vehicle number is more truthful
   but no longer verbatim. Flagged for a decision, not treated as a defect.

---

## C3 Detalle vehículo — FAIL

Screenshots: `%TEMP%\sv1_c3.png`, `sv1_c3b.png` · dumps: `uiV1_c3.xml`, `uiV1_c3b.xml`

Present and correct:

- `TopAppBar` `Detalle=Pantalla` — `arrow_back_ios_new` lead (**renders and works here**),
  title `Garaje`, bell trail. PASS.
- `Card/Pickup/=Detalle` — full-bleed photo, `ACTIVO` badge, `DIESEL 2.8L` chip, `Cambiar foto` FAB,
  `72,450 km` velo.
- `TabRow` — `Información` active, `Historial OT` + counter `4`, `Alertas` + orange dot.
- Kilometraje card — `KILOMETRAJE REGISTRADO`, `72,450` `km`, `Último registro:` / `Hoy, 08:30 AM`.
- `MANTENIMIENTO PRÓXIMO` + `en ~500 km` pill + full body copy.
- `Ficha Técnica` + `Verificada por Pits360` verified badge; `Marca & Modelo` `Toyota` `HILUX`;
  `Año Fabricación` `2022`; `Transmisión` `Automática 6 vel.`;
  `Motor / Tipo Combustible` `2.8 TDI Diésel D-4D (204 CV Intercooler)`.
- **`Número de Chasis / VIN` = `8AJHA8CD3N019****`** — masked exactly as the blueprint, with copy icon. PASS.
- `Agendar` + `Descargar ficha técnica PDF`; `BottomNav` `ActiveTab=Garaje` active. PASS.

### Delta — `FAB/=Editar` label is visually clipped

Blueprint node 416:2873 is a `102x28` pill containing `edit` + the label **`Actualizar`**
(`.c3-editar-txt`, 12/600).

- `uiautomator` reports the node text as `Actualizar`, so the string in the layout is correct.
- The **rendered** pill shows only **`Actual`** (`%TEMP%\sv1_c3.png`, and again in `sv1_c3b.png`) —
  the label is cut off with no ellipsis. The pill is under-measured for its content at this density.

This is one of the two items the verification brief called out by name for C3, and it is a visible
copy defect: the primary affordance for updating odometer reads as a truncated word.

Secondary:

2. **`Último registro:` / `Hoy, 08:30 AM` collide** — the label's trailing space is lost, rendering
   as `Último registro:Hoy, 08:30 AM`. Blueprint `416:2877` is a two-span frame with a gap.

---

## C4 Añadir vehículo — FAIL

Screenshots: `%TEMP%\sv1_c4.png`, `sv1_c4b.png` · dumps: `uiV1_c4.xml`, `uiV1_c4b.xml`

**No crash** on entry from the Garaje FAB (`logcat FATAL` empty). Not saved, as instructed.

Present and correct:

- `TopAppBar` — back arrow (works), title `Agregar Vehiculo` (verbatim, tilde-less), bell.
- Header `Datos del Vehículo` + `Registra la información técnica para programar avisos de
  mantenimiento y telemetría en tiempo real.`
- `FOTO DEL VEHÍCULO` + upload field `Añadir foto del vehículo (opcional)` / `Formatos PNG, JPG hasta 5MB`.
- `Placa / Matrícula *` (badge glyph, full width).
- `Tipo de combustible *` + `Selección requerida` + 2x2 `Gasolina` / `Diésel` / `Eléctrico` / `Híbrido`
  with `Gasolina` selected.
- `Kilometraje actual *` full width.
- **`Color del vehículo` + `(Opcional)`** with 5 swatches, orange selected + check. PASS.
- **`Activar recordatorios automáticos de mantenimiento`** switch ON (`sw_recordatorios`) + full
  explanatory copy. PASS.
- Dock `Guardar` (check_circle) + `Descartar` (cancel); `BottomNav` `ActiveTab=Garaje` active.

### Delta — `Año de fabricación` label truncated, and select row mis-assigned

This is the second item the brief flagged by name.

1. **`Año de fa...` is truncated.** The select renders `Año de fa...` instead of `Año de fabricación *`.
   Verified in both `%TEMP%\sv1_c4.png` and `%TEMP%\sv1_c4b.png`.
2. **Root cause: Año occupies a half-width slot.** Blueprint structure is a 2-column row holding
   `Modelo *` + `Modelo *` (the designer's duplicated label, nodes 416:2965/2966), followed by
   `.c4-select-ancho` — a **full-width** `Año de fabricación *` (416:2967). The build has one
   `Modelo *` and drops `Año` into the half-width second column, so the longer label cannot fit.
   The duplicated-`Modelo` defect from Figma was (correctly) not reproduced, but the full-width
   `Año` slot was lost with it.

---

# totals: 4 pass / 3 fail  (1 N/A)

| Screen | Verdict |
|---|---|
| A1 Splash | PASS |
| A2 Login | PASS |
| A3 Registro | **FAIL** |
| A4 Role | N/A (internal router, no blueprint) |
| C1 Home | PASS |
| C2 Garaje | PASS |
| C3 Detalle vehículo | **FAIL** |
| C4 Añadir vehículo | **FAIL** |

## Top remaining issues (prioritized)

1. **A3 Registro has no back arrow — dead end without system back.** `top_app_bar` is an empty
   ViewGroup; the blueprint requires `arrow_back_ios_new`. Tapping the bar does nothing. Highest
   severity: this is a navigation dead-end, not a cosmetic gap. Fix in `fragment_registro.xml` +
   wire `Navigation.findNavController(v).navigateUp()`.
2. **Two FAB/label truncation bugs, same root cause — fixed-width pills under-measured at 3x.**
   C3 `Actualizar` → renders `Actual`; C4 `Año de fabricación *` → renders `Año de fa...`. The C4
   case additionally needs the layout fix: `Año de fabricación` must be a full-width row, not the
   second half-width column (blueprint `.c4-select-ancho`). Verify by rendering at 3x, not only at
   mdpi.
3. **C3 `Último registro:` / `Hoy, 08:30 AM` run together** — missing gap between the two spans of
   blueprint node 416:2877.
4. **A2 Login logo badge missing** — A1 and A3 both render the 19x19 dark badge over the logo square;
   A2 does not. Inconsistent auth branding.
5. **A3 `Head` is left-aligned and its subtitle is ~16px** — blueprint 56:238 is `CENTER/CENTER` with
   a 10px/500 subtitle.
6. **Unbranded OS launch surface** — cold start shows the stock green Android robot icon for ~1.4s
   before `SplashFragment`. Needs a branded `windowSplashScreenAnimatedIcon`.
7. **Decision needed, not a defect:** C2 shows `45,120 km` on the Amarok where the blueprint reuses
   `72,450 km` on both cards. Also A3-Registro renders Light while Figma's only authored Dark screen
   is Dark.