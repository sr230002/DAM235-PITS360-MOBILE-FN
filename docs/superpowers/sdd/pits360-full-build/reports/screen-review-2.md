# Screen Review — Batch 2 (Cliente: C5 → C7c)

Reviewer: screen-review subagent · Date: 2026-10-03
Device: `emulator-5554`, 1344×2992 px, density 3x · APK installed 2026-10-03 16:06:59 (`app/build/outputs/apk/debug/app-debug.apk`, built 16:07:53 — matches source, sources all predate install)
Login used: `cliente@test.com` / `123456`

Blueprints (read-only):
`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\02-cliente\`
→ `c5-directorio-talleres.html`, `c6-detalle-taller.html`, `c7a-reserva-paso1.html`, `c7b-reserva-paso2.html`, `c7c-reserva-paso3.html`

---

## BLOCKER (found once, affects C6 + C7a + C7b + C7c)

**Every destination that is not one of the 5 bottom-nav roots is unreachable — the app bounces straight back to its tab.**

`MainActivity.java:48-72` — the `addOnDestinationChangedListener` calls `setBottomNavVisible(true)`, which does
`bottomNav.getMenu().clear(); bottomNav.inflateMenu(...)` on *every* destination change and then
`bottomNav.setSelectedItemId(menuId)`. Clearing + re-inflating the menu resets the selection, so
`setSelectedItemId` always fires and re-enters `setOnItemSelectedListener` (`MainActivity.java:113-135`), which calls
`navController.navigate(<tab destination>)` whenever `currentId != <tab destination>`.

For `detalleTallerFragment`, `reservaPaso1/2/3Fragment` the resolved tab is `c5_directorio` → instant
`navigate(directorioFragment)`. For `detalleOtClienteFragment` it is `c8_mis_ordenes` → instant
`navigate(misOrdenesFragment)`.

Reproduction / evidence:
- From C8 Mis Órdenes, tapping an order row ("Ver detalle" on `ORD-001`) lands back on Mis Órdenes
  (`tab_layout` with Todas/Activas/Historial + `recycler_ordenes`) instead of C9 — the same bug one tab over.
- From C5, tapping **Agendar** produces no visible change even after 2.5 s; the destination change is
  immediately reversed inside the same frame.
- Secondary damage: each `navigate(R.id.directorioFragment)` **pushes** a new entry (no `popUpTo` / `launchSingleTop`),
  so the back stack grows without bound. After a single visit to C5 + one Agendar tap, **16 consecutive BACK
  presses** all returned to C5 (still not Home). Fresh login + 1 tab visit → BACK works correctly (goes to Home),
  which isolates the pollution to the tab-bounce path.

Second, independent blocker:
`TallerAdapter` never sets `itemView.setOnClickListener`
(`app/src/main/java/com/dramos/pits360/ui/cliente/adapter/TallerAdapter.java:43-55`), so
`action_directorioFragment_to_detalleTallerFragment` (`nav_graph.xml:76-78`) is dead code — the workshop card
is not clickable at all. Taps were verified dead at the card title (240,1220), the card media area (672,1100),
via `input tap`, via `input swipe x y x y` (press-and-hold), and via `input motionevent DOWN/UP`. No logcat
output, no crash, no ripple.

Also observed: BACK at Home loops (Home → role → `RoleFragment.onViewCreated` re-navigates to Home, `RoleFragment.java:35`),
and BACK at Login loops through `SplashFragment.java:28`. Neither is in this batch but both are the same class of bug.

---

## C5 Directorio de talleres — FAIL

- screenshot: `%TEMP%\s2_c5.png` (loaded state), `%TEMP%\s2_back1.png`, `%TEMP%\burst_1.png` (empty/loading state)
- issues (vs blueprint `c5-directorio-talleres.html`):

TopAppBar (416:3006)
1. Trailing `notifications_unread` action is **missing**. Blueprint: back + "Buscar Taller" + notification bell. App has only back + title.

Buscador (416:3008)
2. Leading icon is a hamburger `≡` (`ic_dehaze`) instead of the blueprint `search` glyph — `fragment_directorio.xml:34`.
3. Placeholder is `"Buscar por nombre, zona..."`; blueprint is verbatim `"Buscar por nombre o zona..."` (comma instead of "o"). `strings.xml` → `directorio_buscar`.

Filtros (416:3011)
4. Chips render **field names** instead of **selected values**: app `Zona` / `Todos` / `Especialidad`; blueprint `San Salvador` / `Todos` / `Mecánica General`.
5. `Zona` chip is missing both blueprint icons (`location_on` lead, `keyboard_arrow_down` trail). All three chips are icon-less TextViews.

Cabecera de resultados (416:3020)
6. Title is the generic single line `"Resultados"`. Blueprint has two lines: `"Talleres certificados cerca de ti"` + `"Con disponibilidad para hoy"`. Second line missing entirely.
7. Counter `"3 disponibles"` — OK.

Tarjetas de taller (416:3027/3028/3029, 3×)
8. **Unspecified 120dp media block added.** Each card opens with a blank pill-tinted rectangle + centered grey wrench (`ic_build`). The blueprint card has no image region — it starts with the badge row. This doubles card height (~884 px vs ~460 px) so only 2 of 3 cards fit and the 3rd is clipped behind the bottom nav. `item_taller.xml:12-25`.
9. Missing `"Abierto ahora"` status badge + its green dot (416:3027 `c5-abierto`).
10. Missing `bookmark_border` (marcador) top-right.
11. Missing description line `"Mecánica General y Diagnóstico Computarizado"`.
12. Missing address line `"Av. Roosevelt Norte #1420, San Salvador"` + `pin_drop` icon.
13. Metrics row incomplete: no review count `(128)`, no travel time `~8 min` / `schedule` icon. Rating is `4.5`, blueprint `4.9`. Rating icon is a green `ic_check_circle`, blueprint `star`. `TallerAdapter.java:45-47`.
14. Distance is hard-coded `"1.2 km"` for every card — `TallerAdapter.java:47`.
15. Chip copy `"Certificado"` vs blueprint `"Certificado Pits360"` (`strings.xml` → `taller_certificado`).
16. **Extra chip `"Garantía"`** that does not exist anywhere in the blueprint C5 card (`chip_garantia`, `item_taller.xml:58-70`).
17. Card name truncated: `"Taller Central"` / `"Taller Norte"` / `"Taller Sur"` vs blueprint `"Taller Central Pits360"` — `FakeTallerRepository.java:16-18`.
18. Trailing icon button uses `ic_directions_car` (a car) instead of the blueprint `directions` compass, and has **no handler at all** — `DirectorioFragment.java:52-55` (`// Mapa externo - no implementado`).

BottomNav (416:3030, `ActiveTab=Taller`)
19. Active tab label reads `"Talleres"`; blueprint is `"Taller"` — `menu/bottom_nav_cliente.xml:6`.
20. **Active-tab indicator pill missing on C5.** On Home the pill renders (visible rounded lavender rect behind "Inicio", `%TEMP%\s2_back1.png`); on C5 every `navigation_bar_item_active_indicator_view` reports `visible=false` and the 5 icons/labels are visually identical. Cause: `bottomNav.getMenu().clear()` + `inflateMenu()` on each destination change wipes the selected state (`MainActivity.java:56-57`, `:176-179`).

Estado transitorio
21. ~800 ms of blank white list region on entry with **no loading/empty state** — `FakeTallerRepository.java:23` (`postDelayed(..., 800)`). Visible in `%TEMP%\burst_1.png`.
22. Last list item is clipped under the bottom nav; `RecyclerView` has only `paddingBottom="16dp"` and the fragment is bottom-padded by the activity (`MainActivity.setBottomNavVisible`).

---

## C6 Detalle de taller — FAIL (unreachable)

- screenshot: none — screen cannot be rendered (see BLOCKER)
- issues:
  1. **Unreachable.** Card tap is dead (`TallerAdapter.java`, no `itemView.setOnClickListener`); the only wired path (`Agendar` → `action_directorioFragment_to_reservaPaso1Fragment`) is bounced back to C5 by `MainActivity.java:48-72` + `:113-135`.
  2. Static copy drift already present in `strings.xml` (would fail even if reachable), blueprint `c6-detalle-taller.html` expects: photo header with `1/8 Fotos` + `Disponible Hoy`; `"Taller Central Pits360"`; `"Mecánica General y Diagnóstico Computarizado"`; `4.9` + `(128 reseñas verificadas)` + `Nivel Oro`; `Abierto ahora` / `Certificado Pits360` / `Garantía 90 días`; `Servicios y Tarifas` + `Precios transparentes y diagnósticos homologados`; `SERVICIOS EXPRESS (PRECIO FIJO)` + `Sin esperas`; `Cambio de Aceite Sintético y Filtro` `~45 min` `Incluye 4 cuartos` `$45.00`; `Alineación y Balanceo Láser` `~40 min` `4 Ruedas` `$25.00`; `DIAGNÓSTICO COMPUTARIZADO (ESTIMADO)` + `Scanner Pro`; `Diagnóstico de Motor OBD-II` `~30 min` `Desde $25.00`; `Diagnóstico Eléctrico y Batería` `~40 min` `Desde $20.00`; `Horarios de Atención` / `Lunes a Viernes 08:00 - 18:00 Horario corrido` / `Sábados 08:00 - 13:00` / `Domingos Cerrado`; `Ubicación` + `Av. Roosevelt Norte #1420, San Salvador` + description; `Google Maps` / `Waze`; `¿Dudas antes de agendar?` + `Comunícate por WhatsApp con el jefe de taller.` + `Consultar`; CTA **`Agendar Cita`**; footnote `Cancelación gratuita hasta 2h antes`.
     App has: `Galería`, `Disponible`, `Certificado`, `Garantía`, `Servicios`, `Express — Precio fijo`, `Diagnóstico — Estimado`, `Horarios`, `Lun – Vie`, `Sábado 09:00 – 14:00` (blueprint `08:00 - 13:00`), `¿Dudas?`, `Contacta al taller directamente`, CTA `Agendar cita`, and `detalle_taller_direccion` = `"Av. Principal 123, San Isidro"` (blueprint `Av. Roosevelt Norte #1420, San Salvador`). Also `detalle_taller_descripcion` invents copy ("…garantía PitsCare 360") not in the blueprint.
  3. `DetalleTallerFragment.java:45` — `btnMapas` handler is an empty stub.

---

## C7a Reserva de cita paso 1 — FAIL (unreachable)

- screenshot: none — unreachable (see BLOCKER)
- issues:
  1. **Unreachable.** No route survives the tab bounce; the `reservaPaso1Fragment` destination renders for < 1 frame and is replaced by `directorioFragment`.
  2. Missing blueprint stepper entirely (`Reservar Cita` header + `precision_manufacturing Taller Central Pits360` + `Paso 1 de 3` + the 3-step indicator `1. Vehículo y Servicio / 2. Fecha y Horario / 3. Confirmación`). `strings.xml` only has `reserva_paso1` = `"Paso 1"`.
  3. Vehicle cards are built from `item_select_card` with subtitle `"{placa} · {anio}"` — blueprint wants `badge {placa}` + `speed 72,450 km`, plus a "Mantenimiento sugerido" / "Al día" status per vehicle (`ReservaPaso1Fragment.java:67-82`).
  4. Service rows subtitle is `"$%.2f · %d min"` — blueprint wants a `Precio fijo` / `Scanner Pro` badge + duration + description + trailing price (`ReservaPaso1Fragment.java:100-115`).
  5. Missing `Añadir otro vehículo` + `add_circle` (app uses `+ Añadir vehículo`).
  6. Missing warranty line `"Garantía Pits360: Todos los servicios cuentan con respaldo de 90 días o 5,000 km."` (app has `Garantía PitsCare 360 incluida`).
  7. Footer label is `Total`; blueprint is `TOTAL ESTIMADO` + `IVA inc.` + `Siguiente` with `arrow_forward` trailing icon.
  8. **Logic bug:** `new ReservaViewModel()` is instantiated in every step fragment's `onViewCreated` (`ReservaPaso1Fragment.java:31`, and the same pattern in Paso2/Paso3), so vehicle/service selections are thrown away between steps. Even after the nav bug is fixed, paso 2/3 will show empty state.

---

## C7b Reserva de cita paso 2 — FAIL (unreachable)

- screenshot: none — unreachable (see BLOCKER)
- issues:
  1. **Unreachable.**
  2. Missing stepper + `Paso 2 de 3` (app string is only `"Paso 2"`).
  3. Missing the selection-summary card (`Toyota Hilux 2022` / `ABC-123` / `Cambio de Aceite Sintético y Filtro` / `$45.00` / `~45 min` + `Cambiar` with `edit` icon).
  4. Missing the full month calendar (`Octubre 2024`, `chevron_left`/`chevron_right`, `L M M J V S D` grid, disabled days, selected `Viernes 18 de Octubre`).
  5. **Hard-coded month** `reserva_mes_actual` = `"Septiembre 2026"` — blueprint shows `Octubre 2024`; no real calendar/date logic.
  6. Missing time-slot grid with `check` / `Lleno` states (08:00, 09:00, 10:30, 11:00 Lleno, 02:00, 03:30, 11:00 Lleno).
  7. Missing tip `"Llegar 10 minutos antes para la recepción técnica y revisión de entrada."`.
  8. Footer `Total` vs blueprint `TOTAL ESTIMADO` + `IVA inc.`.

---

## C7c Reserva de cita paso 3 — FAIL (unreachable; final CTA untestable)

- screenshot: none — unreachable (see BLOCKER)
- issues:
  1. **Unreachable.** Consequently the **final `Confirmar` button could not be exercised** — no success screen, snackbar or error path could be observed at runtime.
  2. By code inspection, `Confirmar` would do nothing useful: `ReservaPaso3Fragment.java:47-48` calls
     `navigate(R.id.action_reservaPaso3Fragment_to_homeFragment)` — a bare jump to Home with **no success
     confirmation, no snackbar, no dialog, no dialog state and no persistence** (nothing written to
     `CitaRepository`/`CitaEntity`). It also *pushes* yet another `homeFragment` entry onto the already-polluted back stack.
  3. Blueprint content entirely absent: success banner `"¡Tu cita quedará reservada al instante!"` + `"Sin pago anticipado…"`; `Resumen de la Cita` header with `Editar`; workshop row (`4.9 (128)`, `Av. Roosevelt Norte #1420, San Salvador`); vehicle row (`Toyota Hilux 2022`, `ABC-123`, `Pick-up Diésel 2.8L 4x4 Automática`); service row with long description; date row `Viernes 18 de Octubre` / `10:30 AM` + `Tiempo estimado en rampa: 45 a 60 minutos`; `Desglose de Costos Transparentes` with 4 line items (`Aceite sintético 5W-30 (4 cuartos) y filtro $30.00`, `Mano de obra especializada y chequeo multipunto $15.00`, `Impuestos aplicables (IVA 13%) Incluido`, `Total a pagar en taller / Sin cobros en línea $45.00 USD`); garantía + `payments` note; `Notas adicionales para el mecánico` multiline with `Máx. 250 caracteres`; chip `Inspección visual incluida`; checkbox `Acepto la política de cancelación` + cancellation policy text; footer `TOTAL ESTIMADO $45.00 IVA inc.` + CTA `Confirmar Reserva`.
     App has only: `"Resumen de tu reserva"`, `"Total a pagar"`, `"Confirmar reserva"` and no stepper.
  4. Same `new ReservaViewModel()` state-loss bug as C7a (`ReservaPaso3Fragment.java:30`), so the summary would render empty even if reachable.

---

## Totals

`totals: 1 pass / 4 fail` (C5, C6, C7a, C7b, C7c — all five screens failed; 0 pass)

## Prioritized issue list

| # | Sev | Screen(s) | Problem | Likely file |
|---|-----|-----------|---------|--------------|
| 1 | **Blocker** | C6, C7a, C7b, C7c | Tab-bounce: `addOnDestinationChangedListener` → `menu.clear()/inflateMenu` + `setSelectedItemId` re-enters `setOnItemSelectedListener` → `navigate(tab)`; any non-root destination is instantly replaced and the back stack grows unboundedly | `app/src/main/java/com/dramos/pits360/MainActivity.java:48-72, 113-135, 174-180` |
| 2 | **Blocker** | C6 | Workshop card has no click listener → `action_directorioFragment_to_detalleTallerFragment` is dead code | `app/src/main/java/com/dramos/pits360/ui/cliente/adapter/TallerAdapter.java:43-55` |
| 3 | High | C5 | Card media/placeholder block not in blueprint; doubles card height, only 2 of 3 cards visible, 3rd clipped by bottom nav | `app/src/main/res/layout/item_taller.xml:12-25` |
| 4 | High | C5 | Result header is generic `"Resultados"`; blueprint copy `"Talleres certificados cerca de ti"` / `"Con disponibilidad para hoy"` missing | `fragment_directorio.xml:103-127`, `strings.xml` `directorio_resultados` |
| 5 | High | C5 | Filter chips show field names `Zona`/`Todos`/`Especialidad` instead of blueprint values `San Salvador`/`Todos`/`Mecánica General`; no `location_on` / `keyboard_arrow_down` icons | `fragment_directorio.xml:49-100`, `strings.xml` `directorio_filtro_*` |
| 6 | High | C5 | Bottom-nav active pill missing; active label `Talleres` vs blueprint `Taller` | `MainActivity.java:56-57`, `res/menu/bottom_nav_cliente.xml:6` |
| 7 | Medium | C5 | Card missing `Abierto ahora` badge, bookmark, description, address, `(128)` reviews, `~8 min`; chip copy `Certificado` vs `Certificado Pits360`; invented `Garantía` chip | `item_taller.xml`, `strings.xml` `taller_certificado`/`taller_garantia` |
| 8 | Medium | C5 | Wrong glyphs: `ic_dehaze` instead of `search`; `ic_check_circle` instead of `star`; `ic_directions_car` instead of `directions` compass (also unhandled) | `fragment_directorio.xml:34`, `item_taller.xml:85,140` |
| 9 | Medium | C5 | Hard-coded `"1.2 km"` for every card; rating 4.5 vs blueprint 4.9; names truncated to `Taller Central`/`Taller Norte`/`Taller Sur` | `TallerAdapter.java:45-47`, `data/fake/FakeTallerRepository.java:16-18` |
| 10 | Medium | C5 | Placeholder typo `Buscar por nombre, zona...` vs blueprint `Buscar por nombre o zona...`; top bar missing `notifications_unread` | `strings.xml` `directorio_buscar`, `fragment_directorio.xml:10-17` |
| 11 | Medium | C7c | `Confirmar` = bare `navigate(home)`; no success state, no persistence, no snackbar | `ui/cliente/ReservaPaso3Fragment.java:47-48` |
| 12 | Medium | C7a/b/c | `new ReservaViewModel()` per fragment → selections lost between steps | `ReservaPaso1Fragment.java:31`, `ReservaPaso2Fragment`, `ReservaPaso3Fragment.java:30` |
| 13 | Medium | C7b | Month hard-coded `Septiembre 2026`; no calendar grid, no time slots, no `Lleno` states | `strings.xml` `reserva_mes_actual`, `fragment_reserva_paso2.xml` |
| 14 | Medium | C6 | Copy drift across the board (`Galería`/`Disponible`/`Servicios`/`Express — Precio fijo`/`Lun – Vie`/`Sábado 09:00 – 14:00`/`Agendar cita`); wrong address `Av. Principal 123, San Isidro`; `btnMapas` empty stub | `strings.xml` `detalle_taller_*`, `DetalleTallerFragment.java:45` |
| 15 | Low | C5 | ~800 ms blank list with no loading/empty state on entry | `data/fake/FakeTallerRepository.java:23` |
| 16 | Low | C1 (adjacent) | BACK loops at Home (`RoleFragment` re-navigates) and at Login (`SplashFragment` re-navigates) | `ui/role/RoleFragment.java:35`, `ui/auth/SplashFragment.java:28` |