# Screen Verify Wave 4 — Admin (D1–D7)

**Date:** 2026-10-03
**Device:** emulator-5554, 3x density, 1344x2992
**App:** com.dramos.pits360 (build with content-fix wave)
**Account:** admin@test.com / 123456
**Blueprints:** `pits360-v2-space/figma/html/screens/04-admin/d1..d7`
**Mode:** REVIEW ONLY — no project code modified.

---

## D1 — PASS

Login → admin home. Blueprint `d1-dashboard.html`.

Verified present and correct:
- TopAppBar: `Bienvenido` + bell (`notifications_unread`).
- 4 KPI cards, sub-text fully visible, not clipped:
  - `OTs Pendientes` / `5` / `2 en proceso`
  - `Citas de Hoy` / `8` / `3 completadas`
  - `Alertas de Capacidad` / `2` / `Atención`
  - `Ingresos del Mes` / `$4,250` / `+14% vs meta`
- Section header `Próximas citas de hoy` + `Ver todas (8)` with chevron.
- 3 `ListItem/CitaAdmin` rows bind correctly — no placa↔cliente mixup:

| Hora | Cliente | Placa | Vehículo | Servicio | Estado | Bahía |
|---|---|---|---|---|---|---|
| 10:30 | Carlos Méndez | ABC-123 | Toyota Hilux | Cambio Aceite Sintético | En Rampa | Bahía 02 |
| 11:15 | Rodrigo Silva | MNO-452 | Nissan Frontier | Diagnóstico de Frenos | Recepcionado | Recepción exterior |
| 02:00 | Mariana Vega | PQR-789 | Kia Sportage | Alineación y Balanceo | Confirmada | Bahía 04 asignada |

- `Ver todas (8)` tap → navigates to `Solicitudes de Citas` (D2). Confirmed.
- BottomNav 5 tabs, `Inicio` active.

Deltas: none.
Screenshot: `%TEMP%\sv4_d1.png`

---

## D2 — FAIL (1 delta, non-blocking regression)

Blueprint `d2-solicitudes.html`. Was PASS previously — **no structural regression**, but a content bug is present.

Matches blueprint:
- Title `Solicitudes de Citas`, bell.
- Chips `Pendientes (3)` / `Aprobadas (12)` / `Rechazadas (2)`, `Pendientes` selected.
- 3 `Card/CitaRequest` with avatar, name, phone, `Pendiente` status, vehicle + plate chip, `SERVICIO` / `HORARIO SUGERIDO` columns, price, `Rechazar` (red) / `Aprobar` (primary) buttons.
- BottomNav, `Solicitudes` active.

### Delta 1 — mojibake in info banner (regression)
Blueprint: `3 solicitudes requieren confirmación de horario en el taller.`
App renders: `3 solicitudes requieren confirmaciÃ³n de horario en el taller.`

UTF-8 bytes double-encoded (`ó` → `Ã³`). Confirmed in both the uiautomator dump (`tv_aviso`) and the screenshot. Source is `tv_aviso` string in the solicitudes layout/strings resource. Also observed as `Carlos MÃ©ndez` in the D4 dump, so encoding corruption is not isolated to one view.

Screenshot: `%TEMP%\sv4_d2.png`

---

## D3 — FAIL (4 deltas)

Blueprint `d3-ordenes.html`.

Matches: TopAppBar `Órdenes de Trabajo` + bell; search bar `Buscar por OT, placa o cliente...` + `tune` icon; extended FAB `+ Nueva OT desde Cita`; 5 filter chips with blueprint counts `Todas (18)` / `Recibido (4)` / `En Proceso (7)` / `Finalizado (5)` / `Entregado (2)`; card anatomy OT number + placa chip, vehicle, `Cliente: <name>`, price, servicio box with icon, technician avatar + `Nombre • Bahía NN`; BottomNav `Ordenes` active. FAB flow works: tap → cita picker dialog (3 citas: 10:30 Carlos Méndez, 11:15 Rodrigo Silva, 02:00 Mariana Vega) → tap item → OT detail D4.

### Delta 1 — selected chip `Todas (18)` label invisible
The active chip renders as an empty outlined pill. The `TextView` is present with `text="Todas (18)"` (bounds `[48,471][230,555]`), but its text color resolves to ~white on a white/near-white selected background. Same root cause as D6 Delta 1. Unreadable active-filter state.

### Delta 2 — only 3 OT cards, blueprint specifies 5
Blueprint lists 5 `Card/OrderAdmin` variants: `OT-4892` (EnProceso), `OT-4895` (Recibido), `OT-4889` (EnProceso), `OT-4881` (Finalizado), `OT-4877` (Entregado).
App renders only 3: `OT-4892`, `OT-4895`, `OT-4889`. Scrolled to list end twice — no additional cards. The `Finalizado` and `Entregado` variants from the blueprint are absent, so chip counts (`Finalizado (5)`, `Entregado (2)`) have no backing rows to filter to.

### Delta 3 — status labels do not match blueprint
| Card | Blueprint status | App status |
|---|---|---|
| OT-4892 | `EnProceso` | `En progreso` |
| OT-4895 | `Recibido` | `Completada` |
| OT-4889 | `EnProceso` | `Pendiente` |

Blueprint uses the compact uppercase-ish status tokens that pair with the chips (`Recibido` / `En Proceso` / `Finalizado` / `Entregado`). App uses an unrelated vocabulary (`En progreso` / `Completada` / `Pendiente`) that does not correspond to any chip, so card status and filter chips cannot be reconciled.

### Delta 4 — extra per-card footer row not in blueprint
Each card has an extra footer with `2026-09-15` (ISO date) and a `Ver detalle` text button (`tv_fecha`, `tv_ver_detalle`). The blueprint `Card/OrderAdmin` ends at the technician line — no date, no `Ver detalle` affordance. The ISO `YYYY-MM-DD` format is also inconsistent with the `19 Oct` / `10:20 AM` date style used on D2 and D4.

Screenshots: `%TEMP%\sv4_d3.png`, `%TEMP%\sv4_d3b.png`, `%TEMP%\sv4_fab.png`

---

## D4 — FAIL (1 delta: button label clipping)

Blueprint `d4-detalle-ot.html`. Reached via D3 FAB → cita picker → `OT-4892`.

All blueprint content present and correct:
- Title `OT-4892`, bell.
- Vehiculo block: car icon, `Toyota Hilux 2022`, `2.8 D-4D Diésel • 72,450 km`, `ABC-123` plate chip, `Bahía Hidráulica Norte • Elevador Principal`, `CM` / `Carlos Méndez` / `Cliente Particular • Flota`, `Llamar` button.
- Flujo de Taller: `Paso 2 de 4`, `Estimado: 12:15 PM`, 4 hitos (`Recibido` `10:30 AM` done + note, `En Proceso • Activo` + note + actions, `Finalizado` `Por Iniciar` + note, `Entregado` `Pendiente` + note). **No legacy timeline present** — fix confirmed.
- `TÉCNICO ASIGNADO` + `Reasignar`; `RA` `Roberto Alvarado` `Master` `Técnico Mecánico • Bahía 02` + `unfold_more` chevron.
- Repuestos & Insumos: `2 items cargados`, `Aceite Sintético 5W-30 (4 cuartos)` / `OEM Toyota Castrol Tech • Despachado` / `$30.00`, `Filtro de Aceite Original` / `OEM #90915-YZZD2 • Instalado` / `$12.50`, `Subtotal repuestos e insumos` `$42.50`.
- RESUMEN FINANCIERO: `Repuestos e insumos (2 items)` `$42.50`, `Mano de obra especializada` `$15.00`, `Total OT` / `IVA incluido (13%)` `$57.50`.
- Dock `Cancelar` / `Registrar Pago`.

### Delta 1 — three buttons clip their label vertically
`Avanzar a Finalizado` and `Pausar` (flujo card actions) and `Llamar` (vehiculo block) render with the text baseline cut off — descenders clipped and the label overflowing the button box top/bottom. Visible in both scroll positions. Buttons have a fixed height too short for the text's line box.

- `btn_avanzar` bounds show label center y=1412 while the visible button edge crops the glyphs.
- `btn_llamar` at `[964,689]-[1268,741]` (~52px tall) clips `Llamar`.

Screenshots: `%TEMP%\sv4_d4.png`, `%TEMP%\sv4_d4b.png`

---

## D5 — FAIL (3 deltas) — reachable, but confirm is inert

Blueprint `d5-pago-sheet.html`. **Reachability fix confirmed**: tapping `Registrar Pago` on D4 opens the bottom sheet.

Matches blueprint:
- Drag handle.
- Title `Registrar Pago` + `Cobro y liquidación de orden técnica` + close `✕`.
- Summary card: `OT-4892` chip, `Carlos Méndez`, `Toyota Hilux 2022 • ABC-123`, `TOTAL A COBRAR` `$57.50`.
- `Monto recibido o acordado`, `$` prefix, field prefilled `57.50`, `Total exacto` badge.
- `Método de pago`, two cards `Efectivo · Ventanilla` (`rb_efectivo`) and `Transferencia · Bancaria` (`rb_transferencia`).
- `Confirmar Pago` primary with check icon.
- Footer `Al confirmar, la OT se marcará automáticamente como Entregada`.

### Delta 1 — `Confirmar Pago` produces no feedback and no state change
Tapped 3 separate times, dumping/screenshotting at +350 ms, +600 ms and +900 ms after the tap. Every time the sheet dismisses and D4 renders identically:
- Flow still `Paso 2 de 4`, `En Proceso • Activo`.
- `Entregado` hito still `Pendiente`.
- No Snackbar, no Toast, no dialog, no inline error. `logcat -d` shows no app-side message emission.

So the confirm action is a pure dismiss. The requirement "confirm → feedback + dismiss" is only half met, and the sheet's own footer promise ("la OT se marcará automáticamente como Entregada") is not honored — `tv_paso` stays `Paso 2 de 4` and the `Entregado` hito stays `Pendiente` after payment.

### Delta 2 — payment-method radio state not rendered
Blueprint `SelectCard/PayMethod` renders `radio_button_checked` for Efectivo and `radio_button_unchecked` for Transferencia — selection is visible.
App renders no radio indicator on either card; both look identical and neither reads as selected. `rb_efectivo` / `rb_transferencia` nodes exist but the checked/unchecked visual is absent, so the required-vs-selected distinction is lost. Whether selecting Transferencia changes any state is unverifiable from the UI.

### Delta 3 — method card copy collapsed to one line
Blueprint stacks two lines per card: `Efectivo` / `Ventanilla` and `Transferencia` / `Bancaria` (two-line SelectCard with icon + radio).
App renders a single joined line `Efectivo · Ventanilla` and `Transferencia · Bancaria`, with no leading `payments` / `account_balance` icon.

Screenshots: `%TEMP%\sv4_d5.png`, `%TEMP%\sv4_d5c.png`, `%TEMP%\sv4_d5snack.png`, `%TEMP%\sv4_d5fb.png`

---

## D6 — FAIL (2 deltas)

Blueprint `d6-catalogo.html`.

Matches: TopAppBar `Catálogo` + bell; search `Buscar por servicio, categoría o código...` + `tune`; section headers `SERVICIOS EXPRESS` / `DIAGNÓSTICOS COMPUTARIZADOS` with `Precio Fijo` / `Precio Estimado` badges and item counts (`3 items`, `2 items`); `Activo` pill on every card; edit (pencil) and delete (✕ circle) icon buttons per card; price `·` duration meta; extended FAB `+ Agregar Servicio`; BottomNav `Catalog.` active.

**Add dialog confirmed real, not a snackbar.** FAB tap opens an `AlertDialog` titled `Agregar Servicio` with an input `Nombre del servicio` and `CANCELAR` / `GUARDAR` buttons, scrim dimming the list behind. `CANCELAR` dismisses correctly.

### Delta 1 — chip counts missing
Blueprint: `Todos` `5`, `Express` `3`, `Diagnósticos` `2` — count is a separate frame under each chip label.
App: `Todos` / `Express` / `Diagnósticos` with no counts. Same regression class as D3 Delta 1 but for the count frame rather than the label.

### Delta 2 — selected chip `Todos` label invisible
Active chip renders as an empty orange-outlined pill; `chip_todos` `TextView` has `text="Todos"` but the glyphs are not visible against the selected background. Identical defect to D3 Delta 1 — one shared root cause in the filter-chip selected-state text color.

Minor: blueprint duration format is `~40 min` (tilde prefix); app renders `60 min` / `45 min` / `30 min` with no tilde.

Screenshots: `%TEMP%\sv4_d6.png`, `%TEMP%\sv4_d6b.png`, `%TEMP%\sv4_d6fab.png`

---

## D7 — FAIL (1 delta)

Blueprint `d7-configuracion.html`.

Matches:
- Title `Configuracion de Taller` — **no tilde, correct**.
- Status band `ESTADO DEL SISTEMA` + `check_circle` + `Abierto / Operativo`.
- Taller card `Taller Central Pits360`, `Mecánica General y Diagnóstico Computarizado`, `Sede  Principal` + hub icon, address `Av. Roosevelt Norte #1420, San Salvador`, `+503 2245-8900`, `Lun - Vie: 08:00 - 18:00 · Sáb: 08:00 - 13:00`, `Editar` button.
- `Equipo de Técnicos` + `3 activos` badge.
- 3 `ListItem/Technician` rows, each with avatar, name, specialty, `Bahía NN · Activo` / `Patio de rampa · Activo`, edit + delete icon buttons:
  - `RA` Roberto Alvarado · Mecánica General y Diagnóstico · Bahía 02 · Activo
  - `DL` David López · Sistemas Eléctricos e Inyección · Bahía 04 · Activo
  - `MG` Marcos Guillén · Enderezado, Pintura y Frenos · Patio de rampa · Activo
- `Agregar Tecnico` Button/Dot with arrow.
- `Preferencias del Taller` with `tune` icon and 4 `SwitchRow` (all On):
  - `Notificaciones automáticas a clientes` / `Envío de SMS/WhatsApp en cambios de estado de OT`
  - `Asignación inteligente de bahías` / `Sugerir rampa según tipo de trabajo y disponibilidad`
  - `Aprobación obligatoria de presupuesto` / `Requerir firma o confirmación digital antes de iniciar`
  - `Modo fuera de línea (Offline sync)` / `Permitir registrar avances técnicos sin conexión a internet`
- Footer `Términos de servicio y licencias` / `Pits360 Admin v2.4 · Sistema de Taller Industrial`.
- **No Horarios section present** — fix confirmed.
- BottomNav `Config.` active.

### Delta 1 — extra `Guardar cambios` primary button not in blueprint
A full-width orange `Guardar cambios` button (`btn_guardar`) sits between the preferences card and the footer. The blueprint's button inventory for this screen is exactly `Button/SecondaryIcon` ("Editar") and `Button/Dot` ("Agregar Tecnico") — there is no save CTA. Every other toggle on this screen commits on-change, so this button is both undeclared and functionally redundant with the switches.

Minor: blueprint `Card/PickupSmall` carries a 64×64 taller photo; app substitutes a generic car glyph.

Screenshots: `%TEMP%\sv4_d7.png`, `%TEMP%\sv4_d7b.png`

---

## BottomNav & back-stack — PASS

- 5 admin tabs present on every full screen: `Inicio`, `Solicitudes`, `Ordenes`, `Catalog.`, `Config.` with correct active-indicator and correct `navigation_bar_item_large_label_view` on the selected item.
- Cross-tab navigation D1 → D2 (via `Ver todas (8)`) → D3 → D6 → D7 all land correctly with the expected active tab.
- Back-stack sanity: D3 list → tap card `Ver detalle` → D4 detail → `keyevent 4` → returns to `Órdenes de Trabajo` list with filter chips and OT cards intact. No duplicate-detail stack entry, no exit to login.
- D5 bottom sheet back-press dismisses to D4.

---

## totals: 2 pass / 5 fail

**Pass:** D1, BottomNav/back-stack
**Fail:** D2, D3, D4, D5, D6, D7

---

## Prioritized remaining issues

### P0 — functional break

1. **D5 `Confirmar Pago` is inert.** Sheet dismisses with zero feedback and zero state mutation. Violates the sheet's own footer contract ("Al confirmar, la OT se marcará automáticamente como Entregada") — flow stays `Paso 2 de 4`, `Entregado` hito stays `Pendiente`. Payment capture is the core admin revenue path; confirm must emit feedback and advance the OT to Entregado.

### P1 — content/visual defects (fix wave regressions)

2. **Selected filter-chip label invisible — shared root cause, hits D3 + D6.** The active chip paints an outlined pill with no readable text: D3 `Todas (18)`, D6 `Todos`. `TextView` text is present in the hierarchy, so this is a selected-state text-color/token problem in the chip style, not missing data. Fix one place, both screens resolve.
3. **Mojibake `Ã³` in admin copy — hits D2 and D4.** `confirmaciÃ³n` (`tv_aviso`) and `Carlos MÃ©ndez` (`tv_cliente` on D4, though D1/D3 render the same name correctly, so it is per-layout string corruption). Double-encoded UTF-8 in resource files.
4. **D3 button-label clipping — `Avanzar a Finalizado`, `Pausar`, `Llamar`.** Labels overflow their fixed-height buttons vertically. Same class as the D1 KPI clipping the wave fixed, so the fix pattern (min-height / `wrap_content` / `insets`) likely applies directly.

### P2 — blueprint fidelity

5. **D3 renders 3 of 5 blueprint OT cards.** `OT-4881` (Finalizado) and `OT-4877` (Entregado) missing, leaving the `Finalizado (5)` and `Entregado (2)` chips with no backing data. Fix alongside #6 so filters become meaningful.
6. **D3 status vocabulary does not match its own chips.** Cards say `En progreso` / `Completada` / `Pendiente`; chips say `En Proceso (7)` / `Finalizado (5)` / `Entregado (2)`. Align card status to the chip token set.
7. **D6 chip counts missing.** Blueprint shows `5` / `3` / `2` under `Todos` / `Express` / `Diagnósticos`; app shows labels only.
8. **D7 undeclared `Guardar cambios` button.** Full-width primary CTA absent from the blueprint's button inventory, redundant with the on-change switches.
9. **D5 payment-method cards.** Missing radio checked/unchecked indicator (blueprint `radio_button_checked` / `radio_button_unchecked`), missing `payments` / `account_balance` icons, and two-line label collapsed to `Efectivo · Ventanilla`. With no visible radio, selection state is unverifiable.
10. **D3 undeclared per-card footer row.** `2026-09-15` ISO date + `Ver detalle` button not in blueprint `Card/OrderAdmin`; ISO date format also inconsistent with the `19 Oct` / `10:20 AM` style used elsewhere.

### Notes

- No crashes encountered anywhere in the admin flow. `logcat` clean of `FATAL`/`AndroidRuntime` throughout, including all three `Confirmar Pago` taps.
- D2 is a content-only regression from its prior PASS; no structural change.
- The técnico filter-pill crash mentioned in the brief did not reproduce in any admin path exercised here.