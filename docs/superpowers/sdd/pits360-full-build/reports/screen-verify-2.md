# Screen Verification Wave 2 — Pits360 (com.dramos.pits360)

Device: emulator-5554, 1344x2992 (3x density). App installed and running.
Blueprints: `pits360-v2-space/figma/html/screens/02-cliente/c5..c10`.

Screenshots are in `%TEMP%` (`C:\Users\david\AppData\Local\Temp\`):

| Shot | Path |
|---|---|
| C5 top | `sv2_C5a.png` |
| C5 scrolled | `sv2_C5b.png` |
| C6 top | `sv2_C6a.png` |
| C6 bottom | `sv2_C6b.png` |
| C7a paso1 | `sv2_C7a.png` |
| C7b paso2 (initial) | `sv2_C7b.png` |
| C7b after date+09:00 | `sv2_C7b2.png` |
| C7b after 10:30 | `sv2_C7b3.png` |
| C7c paso3 | `sv2_C7c.png` |
| C7c snackbar + Home | `sv2_C7c_snack.png` |
| C8 all tabs | `sv2_C8a.png` |
| C8 En Proceso | `sv2_C8_proceso.png` |
| C8 Recibido | `sv2_C8_recibido.png` |
| C8 Finalizado | `sv2_C8_fin.png` |
| C9 top | `sv2_C9a.png` |
| C9 bottom | `sv2_C9b.png` |
| C10 top | `sv2_C10a.png` |
| C10 bottom | `sv2_C10b.png` |

No crashes observed (`logcat -d | Select-String FATAL` → clean, only uiautomator VM noise).

---

## C5 — PASS

Directorio de talleres, reached via BottomNav tab `Talleres` (tab correctly highlighted).

Blueprint-faithful:
- Header `Talleres certificados cerca de ti` + subtitle `Con disponibilidad para hoy` ✓
- `3 disponibles` right-aligned ✓
- Chips `San Salvador` (with location pin + caret), `Todos`, `Mecánica General` ✓
- 3 cards, each: `Abierto ahora`, `Certificado Pits360`, name `Taller Central Pits360`,
  `Mecánica General y Diagnóstico Computarizado`, `Av. Roosevelt Norte #1420, San Salvador`,
  `4.9 (128)` + `1.2 km` + `~8 min`, bookmark outline, `Agendar` CTA + directions icon.
  No empty wrench gap ✓
- Bell in TopAppBar ✓

Minor deltas (non-blocking):
- Blueprint TopAppBar has a `search` icon next to the bell; app only has the magnifier inside
  the `Buscar por nombre o zona...` field.
- Blueprint bottom nav label is `build Talleres` vs app `Talleres` — icon/label equivalent, OK.

## C6 — PASS

Detalle taller (tapped first card). Screenshot `sv2_C6a.png` / `sv2_C6b.png`.

Verbatim match confirmed:
- `1/8 Fotos` (orange) + `Disponible Hoy` (green) ✓
- `Taller Central Pits360`, `Mecánica General y Diagnóstico Computarizado`,
  `4.9 (128 reseñas verificadas) • Nivel Oro` ✓
- Trust row: `Abierto ahora` / `Certificado Pits360` / `Garantía 90 días` ✓
- `Servicios y Tarifas` + `Precios transparentes y diagnósticos homologados` ✓
- `SERVICIOS EXPRESS (PRECIO FIJO)`: Cambio de Aceite Sintético y Filtro `~45 min · Incluye 4 cuartos · $45.00`,
  Alineación y Balanceo Láser `~40 min · 4 Ruedas · $25.00` ✓
- `DIAGNÓSTICO COMPUTARIZADO (ESTIMADO)`: Motor OBD-II `~30 min · Scanner Pro · Desde $25.00`,
  Eléctrico y Batería `~40 min · Scanner Pro · Desde $20.00` ✓
- `Horarios de Atención`: `Lunes a Viernes 08:00 - 18:00` (+`Horario corrido` chip), `Sábados 08:00 - 13:00`, `Domingos Cerrado` ✓
- `Ubicación` address + `Google Maps` + `Waze` buttons ✓
- WhatsApp consult card `¿Dudas antes de agendar? Comunícate por WhatsApp con el jefe de taller.` + `Consultar` ✓
- CTA `Agendar Cita` + footnote `Cancelación gratuita hasta 2h antes` ✓
- BottomNav `Talleres` active ✓

Minor deltas (non-blocking): service rows omit the blueprint's leading `oil_barrel` glyph, the
trailing `chevron_right`, the `Sin esperas` badge and the `Precio fijo` chip; the Eléctrico row
says `Scanner Pro` where the blueprint says `Alternador/Arranque`.

## C7a — PASS

Reserva paso 1 (`Agendar Cita` → `sv2_C7a.png`).

- Steps `Paso 1 / Paso 2 / Paso 3` with Paso 1 active ✓
- `1. Selecciona tu vehículo` + `Elige el auto que recibirá el servicio técnico`,
  preselected `Toyota Hilux 2022` (orange outline), second option `Volkswagen Amarok 2021` ✓
- `+ Añadir otro vehículo` — single plus, no double-plus ✓
- `2. Selecciona el servicio` + `Precios transparentes y repuestos homologados`,
  preselected `Cambio de aceite ~60 min · $45.00` ✓
- Garantía footnote `Garantía Pits360: Todos los servicios cuentan con respaldo de 90 días o 5,000 km.` ✓
- Footer `TOTAL ESTIMADO $45.00 IVA inc.` + `Siguiente` ✓
- Back arrow + bell in TopAppBar ✓

Deltas (data/visual, non-blocking for the listed scope):
- Plate bug: both vehicles show `ABC-123`; blueprint has `XYZ-789` for the Amarok. Same bug in C10.
- Missing step naming: blueprint shows `Paso 1 de 3` + `1. Vehículo y Servicio / 2. Fecha y Horario / 3. Confirmación`
  and the workshop name `Taller Central Pits360`; app shows bare dots + `Paso N`.
- Service rows lack blueprint's `Precio fijo` chip and detail lines
  (`Incluye revisión multipunto de 21 pasos`, `Calibración computarizada 4 ruedas`).
- Third service is `Balanceo ~30 min · $25.00`; blueprint third option is `Diagnóstico de Motor OBD-II … $25.00`.

## C7b — PASS (with caveats)

Reserva paso 2 (`Siguiente` from paso 1 → `sv2_C7b.png`).

- Steps: Paso 1 green/done, Paso 2 orange active, Paso 3 grey ✓
- `Selecciona fecha` + `Días hábiles disponibles`, month header `Octubre 2026`, working day grid ✓
- `Horarios disponibles` + `Turnos en Taller Central para servicio rápido (~45 min)` ✓
- All 6 required slots present: `08:00 AM`, `09:00 AM`, `10:30 AM`, `11:00 AM`, `02:00 PM`, `03:30 PM` ✓
- `Llegar 10 minutos antes para la recepción técnica y revisión de entrada.` ✓
- Footer `TOTAL ESTIMADO $45.00 IVA inc.` + `Siguiente` ✓

Caveats found while testing (functional, see remaining issues):
- Slot selection IS registered (highlight moves 09:00 → 10:30) but renders as a pale grey
  fill; `selected="false"` in the uiautomator dump. Blueprint expects the Selected slot with an
  orange fill + `check` glyph. Practically invisible affordance (`sv2_C7b2.png`, `sv2_C7b3.png`).
- `11:00 AM` is not rendered as `Lleno`; all 6 slots look equally available.
- Missing vs blueprint: selected-vehicle summary card (`Toyota Hilux 2022 / ABC-123 / Cambio de
  Aceite Sintético y Filtro / $45.00 / ~45 min / Cambiar`), weekday header row (`L M M J V S D`),
  month chevron navigation, and the `Fecha seleccionada: …` label.

## C7c — FAIL

Reserva paso 3 (`sv2_C7c.png`).

Passing:
- Steps Paso 1 green, Paso 2 green, Paso 3 orange ✓
- `Resumen de tu reserva` card: Vehículo `Toyota Hilux 2022`, Taller `Taller Central Pits360`,
  Servicio `Cambio de aceite`, Fecha y hora, Garantía `PitsCare 360 activa` ✓
- **Total is `$45.00`, not `$0.00`** ✓
- `Confirmar Reserva` → snackbar `Cita confirmada con exito` ✓ → navigates to Home ✓
  (`sv2_C7c_snack.png` shows the snackbar over the Home screen, bell/Bienvenido header).

Failing deltas vs the expected state and blueprint:
1. **`TOTAL ESTIMADO` + `IVA inc.` are absent on C7c.** The screen shows only an inline
   `Total a pagar / $45.00` card and then the `Confirmar Reserva` button. The blueprint footer
   (`TOTAL ESTIMADO $45.00 IVA inc.` before `Confirmar Reserva`) is missing. (Those labels do
   exist on paso 1 / paso 2, so the footer bar was dropped only on paso 3.)
2. **No garantía footnote.** Only the chip `Garantía / PitsCare 360 activa` inside the summary
   card. Blueprint requires the footnote `Garantía Pits360: 90 días o 5,000 km en repuestos y
   mano de obra.` plus `Pagas directamente en el taller al retirar tu auto tras la conformidad.`
3. Also missing from the blueprint: `Desglose de Costos Transparentes` breakdown,
   `Notas adicionales para el mecánico (opcional)` field, the `Acepto la política de cancelación`
   checkbox and its policy text.
4. **Date bug (functional).** Calendar showed `Octubre 2026` and I selected day `1`; the summary
   renders `Lun 1 Sep · 10:30 AM` — month/year and weekday come from a different date source
   than the grid (1 Sep 2026 is a Tuesday, 1 Oct 2026 a Thursday).

## C8 — PASS

Mis órdenes, reached via BottomNav `Citas` (tab correctly highlighted).

- Header card `3 órdenes registradas` / `1 activa en taller hoy` + `Agendar` ✓
- Title `Mis Ordenes` (blueprint spelling, no accent) ✓
- 4 tabs `Todas (4)` / `En Proceso (1)` / `Recibido (1)` / `Finalizado (2)` ✓
- Filtering verified on tap: Todas → ORD-001/002/003; En Proceso → ORD-001 only;
  Recibido → ORD-003 only; Finalizado → ORD-002 only. Active tab gets orange text + underline ✓
- FAB `+ Nueva Cita` ✓
- Ayuda card `¿Dudas con tu orden? / Habla directo con tu asesor de servicio` + `Contactar` ✓
- Bell in TopAppBar ✓

Delta (data model, non-blocking for the listed scope): the order cards use the legacy
`ORD-00x` schema (`Toyota Corolla 2020 · ABC-123`, `Taller Central`, `2026-09-15`,
`Total S/ 350.00`, badges `En progreso` / `Completada` / `Pendiente`) instead of the
blueprint's `OT-4892` / `OT-4877` / `OT-4801` cards with service name, `chevron_right`,
progress (`Avance del servicio 65% completado`), delivery estimate and
`Garantía 90 días` badge. Header/tab counts (`3 órdenes registradas` vs `Todas (4)`) match the
blueprint's own inconsistency.

## C9 — FAIL

Detalle OT, reached by tapping the ORD-001 row.

Passing:
- Notas del Técnico card, `RC Roberto Castellanos.` + body text + `Evidencia fotográfica adjunta` / `1 foto de inspección subida (10:48 AM)` / `Ver` ✓
- Desglose de Costos: `Repuestos originales (2 items) $42.50` and `Mano de obra especializada $15.00` ✓
- Ayuda card `¿Dudas con tu orden?` + `Contactar` ✓
- Línea de tiempo (`Ingreso`, `Diagnóstico`, `Reparación`, `Entrega` with `Completado` /
  `En curso` / `Pendiente`) ✓
- BottomNav `Citas` active ✓

Failing deltas:
1. **Total is wrong.** `Total a pagar en taller` renders `$350.00`; the blueprint (and the
   arithmetic of the block directly above it) requires `$57.50`. `Subtotal neto $57.50` is
   displayed two lines above, so the screen contradicts itself.
2. **Currency is mixed.** `Repuestos Utilizados` prices are in soles (`S/ 120.00`, `S/ 45.00`)
   while the cost breakdown below is in dollars (`$42.50`, `$15.00`, `$57.50`, `$350.00`).
3. **Repuestos block does not add up.** The parts table totals `$165.00`, the breakdown claims
   `$42.50` for the same "2 items", and the header badge says `Total S/ 350.00`.
4. Blueprint items absent: `ORDEN DE TRABAJO / OT-4892` header block, workshop/vehicle summary
   with `Inicio: 10:30 AM`, `Entrega est.: 11:45 AM`, `Progreso estimado 65% completado`,
   `Garantía 90 días`, and the per-timeline-step timestamps/descriptions.

## C10 — PASS

Perfil, reached via BottomNav `Perfil` (tab correctly highlighted).

- TopAppBar `Mi Perfil` + **settings gear** (not bell) + back arrow ✓
- Avatar `CM` + name `Carlos Méndez`, `carlos.mendez@ues.edu.sv`, `Activo` verified badge ✓
- Stats `Visitas 14`, `Puntos Pits 1,450`, `Garantías 2 Activas` ✓
- `Datos personales` + `Editar`, 4 rows: Nombre completo / Teléfono celular 2525-2525 /
  Correo electrónico / Ciudad · Zona `San Salvador` ✓
- `Mis Vehículos` + `2 registrados`, `Toyota Hilux 2022 / ABC-123 / Mantenimiento en 500 km`,
  `Volkswagen Amarok 2021 / Al día`, `Agregar Tecnico` ✓
- 4 switch rows (3 ON, 1 OFF): `Avisos de mantenimiento`, `Recordatorios de servicio`,
  `Cambios de estado de tu OT`, `Promociones y novedades` with the blueprint's subtitles ✓
- `Seguridad` card: `Centro de Ayuda y Preguntas frecuentes`, `Términos y Privacidad` ✓
- `Cerrar sesión` button + footer `Pits360 v2.4 • Gestión Automotriz` ✓

Deltas (non-blocking for the listed scope):
- Switch row titles differ from the blueprint: `Avisos de mantenimiento` vs
  `Alertas de mantenimiento preventivo`; `Recordatorios de servicio` vs `Recordatorios de citas
  y turnos`; `Cambios de estado de tu OT` vs `Notificaciones de estado de OT en taller`;
  `Promociones y novedades` vs `Promociones y ofertas de repuestos`. Subtitles are verbatim.
- Section header is `Seguridad` (blueprint has no header for those two rows; the help row sits
  under the notification card).
- `Cerrar sesión` uses a lowercase `s`; blueprint uses `Cerrar Sesión`.
- Amarok plate again shows `ABC-123` instead of `XYZ-789`.
- `Ciudad / Zona` value is `San Salvador`; blueprint `San Salvador, El Salvador`.

---

totals: 6 pass / 2 fail

## Prioritized remaining issues

1. **C9 total is wrong** — `Total a pagar en taller $350.00` should be `$57.50` (the block's own
   `Subtotal neto` is `$57.50`). Also reconcile the parts table (`S/ 120.00 + S/ 45.00`) with
   `$42.50`, and pick one currency for the screen. Blocker: cost breakdown is the whole point of C9.
2. **C7c missing footer + garantía footnote** — restore `TOTAL ESTIMADO $45.00 IVA inc.` and the
   `Garantía Pits360: 90 días o 5,000 km…` / `Pagas directamente en el taller…` footnote on paso 3,
   plus the `Desglose de Costos` block, notes field and cancellation-policy checkbox from the blueprint.
3. **C7c date bug** — the summary shows `Lun 1 Sep` while the calendar is on `Octubre 2026` and
   day 1 was selected. Calendar selection and the summary formatter are reading different dates
   (month, year and weekday all disagree).
4. **C7b time-slot selected state is invisible** — the selected slot only gets a pale grey fill
   (`selected="false"`); use the blueprint's Selected style (orange fill + `check`) and render
   `11:00 AM` as `Lleno`.
5. **Amarok plate data bug** — `Volkswagen Amarok 2021` reports `ABC-123` in C10 and `C7a`
   (blueprint: `XYZ-789`). Same vehicle duplicated plate.
6. **C8 order cards still use the legacy `ORD-00x` schema** rather than the blueprint's
   `OT-####` cards with service name, progress bar, delivery estimate and `Garantía 90 días` badge.
7. **C10 switch-row titles** drift from the blueprint (4 rows) and `Cerrar sesión` casing.
8. **Step navigator copy** on C7a/C7b/C7c lacks `Paso N de 3`, the step names
   (`1. Vehículo y Servicio`, `2. Fecha y Horario`, `3. Confirmación`) and the workshop name
   `Taller Central Pits360`.
9. **C7b missing header furniture** — selected-vehicle summary card with `Cambiar`, weekday header
   row, month chevrons and the `Fecha seleccionada: …` label.
10. Cosmetic: C5 TopAppBar is missing the `search` icon; C6 service rows miss their
    `oil_barrel` glyph, `chevron_right`, `Sin esperas`/`Precio fijo` chips, and the Eléctrico row
    says `Scanner Pro` instead of `Alternador/Arranque`.
