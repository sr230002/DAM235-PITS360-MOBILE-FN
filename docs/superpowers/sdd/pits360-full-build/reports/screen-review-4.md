# Screen Review 4 — Técnico role (T1 / T2 / T3)

- **Date:** 2026-10-03
- **Device:** emulator-5554, 1344x2992 px, density 3x
- **APK:** com.dramos.pits360 (installed build)
- **Account:** `tecnico@test.com` / `123456` → routes to técnico role ✅ (verified, lands on Órdenes)
- **Blueprints (READ-ONLY):** `DAM235-PITS360/pits360-v2-space/figma/html/screens/03-tecnico/`
  - `t1-ordenes.html`, `t2-detalle-ot.html`, `t3-perfil.html` (filenames confirmed by glob)
- **Screenshots:** `C:\Users\david\AppData\Local\Temp\s4_T1.png`, `s4_T3.png`, `s4_taller.png`

---

## T1 Órdenes (taller list) — FAIL

**Screenshot:** `C:\Users\david\AppData\Local\Temp\s4_T1.png`
**Blueprint:** `t1-ordenes.html` (416:5016)

Renders. No crash. BottomNav correct. But large structural divergence from blueprint.

### Issues

1. **TopAppBar missing both lead and trail icons.** Blueprint `TopAppBar` (416:5018) = `arrow_back_ios_new` + title + `notifications_unread`. App shows title only, no leading icon, no notification bell. Also **title text is `Órdenes`, blueprint says `Mis Ordenes`** (no tilde on the O). → `pits360_top_app_bar.xml`, `fragment_tecnico_ordenes.xml`
2. **Missing block "JORNADA DE HOY" (416:5020).** Entire 358x114 card absent: `Icon/speed` + `JORNADA DE HOY` label + `Eficiencia:` / `94%` pill + the four counters `4 Asignadas` / `1 En proceso` / `1 Pendiente` / `2 Completas`. Nothing in the app replaces it. → `fragment_tecnico_ordenes.xml`
3. **Filter row wrong component.** Blueprint `Filtros/Estados` (416:5041) = 4 **pill chips** `Todas`(+count badge `4`), `En Proceso (1)`, `Recibido (1)`, `Finalizado (2)`, each with a colored dot (8px, action-primary / info-accent-strong / success-emerald). App uses a `TabLayout` (`tab_layout`) of 3 **underlined text tabs**: `Todas`, `En proceso`, `Finalizadas`. No dots, no count badges, wrong filter set (`Recibido` missing; `Finalizadas` not in blueprint). → `fragment_tecnico_ordenes.xml`
4. **Only 3 order tickets rendered; blueprint has 4** (`416:5043`, `416:5044`, `416:5045`, `416:5046`). The `=Recibido` 4th card (OT-4898 / Ford Ranger Raptor 2023) has no counterpart. Large dead space from y≈1839 to y≈2704 px (≈865 px empty). → `FakeOrdenRepository`, `TecnicoOrdenAdapter.java`
5. **Card content does not match `Card/OrderTicket`.** Blueprint card 1 (En Proceso) carries: OT id + priority chip, vehicle line, plate chip, **service name**, a 3-column data strip (`Ubicación` / `Ingreso` / `Tiempo Est.`), a **progress bar** (`Progreso de ejecución` / `65%` + 6px track), and a footer with `25 min restantes` + action button `Continuar Trabajo`. App card shows only: ORD id, priority chip, status chip, `Toyota Corolla 2020 · ABC-123`, `Taller Central`, divider, date, `Total S/ 350.00`. **No plate chip, no service name, no data strip, no progress bar, no action button.** → `item_orden_tecnico.xml`, `TecnicoOrdenAdapter.java`
6. **Missing per-card status band.** Blueprint each `Card/OrderTicket` has a 4px absolute status band on the left edge (action-primary / info-accent-strong / success-emerald by state). Not present in app cards.
7. **Blueprint data set entirely absent.** Blueprint ids `OT-4892 / OT-4895 / OT-4889 / OT-4898` with `Toyota Hilux 2022`, `Nissan Frontier 2021`, `Hyundai Tucson 2020`, `Ford Ranger Raptor 2023`. App ships `ORD-001 / ORD-002 / ORD-003` with `Toyota Corolla 2020`, `Honda Civic 2019`, `Toyota Corolla 2020`. → `FakeOrdenRepository`
8. **Card surface tint off.** App cards render on a light blue/lavender tint; blueprint `Card/OrderTicket` fill is `--color/bg/surface` (white) with a `--color/border/default` 1px stroke and radius 12. → `item_orden_tecnico.xml`

### Verified OK
- BottomNav present, 3 tabs, correct glyphs (`assignment`, `build`, `person`) and labels `Ordenes` / `Taller` / `Perfil`.
- Active tab correct: **Ordenes** has the pill indicator, bold label; other two inactive.
- No empty/cut/overlapping text inside cards.

---

## T2 Detalle OT técnico — FAIL (HARD CRASH — blocker)

**Screenshot:** none — screen never renders.
**Blueprint:** `t2-detalle-ot.html` (416:5048)

Tapping any order row kills the process **deterministically** (reproduced 2/2 attempts).

```
E AndroidRuntime: FATAL EXCEPTION: main
E AndroidRuntime: Process: com.dramos.pits360, PID: 22719
E AndroidRuntime: java.lang.ClassCastException:
      com.google.android.material.textview.MaterialTextView cannot be cast to android.widget.CheckBox
E AndroidRuntime:     at com.dramos.pits360.ui.tecnico.TecnicoDetalleOtFragment.construirChecklist(TecnicoDetalleOtFragment.java:99)
E AndroidRuntime:     at com.dramos.pits360.ui.tecnico.TecnicoDetalleOtFragment.onViewCreated(TecnicoDetalleOtFragment.java:56)
```

After the crash `topResumedActivity` = `com.google.android.apps.nexuslauncher/.NexusLauncherActivity` (app dead, dropped to launcher).

### Root cause
`TecnicoDetalleOtFragment.construirChecklist()` inflates `android.R.layout.simple_list_item_1` and casts the root to `CheckBox`. That platform layout's root is a `TextView` (resolved as `MaterialTextView`), so the cast can never succeed. The cast is 100% fatal — it is not data-dependent.

**Likely file:** `app/src/main/java/com/dramos/pits360/ui/tecnico/TecnicoDetalleOtFragment.java:99` (fix = inflate `R.layout.item_servicio` or a real `MaterialCheckBox` row; there is no técnico checklist item layout in `res/layout/`).

### Additional gaps visible from the (unrenderable) layout, `fragment_tecnico_detalle_ot.xml`
Even after the cast is fixed, `fragment_tecnico_detalle_ot.xml` does not carry the blueprint sections:

| Blueprint section | App |
|---|---|
| TopAppBar title `OT-4892` + back + bell | present (ids `tv_numero`, `top_app_bar`) — bell absent |
| `416:5052` Vehículo: 63x63 photo card, `Toyota Hilux 2022`, `Chip/Plate ABC-123`, `PRIORIDAD ALTA` | **no photo card**, no plate chip, no priority chip |
| `416:5061` Servicio principal + `oil_barrel` | absent |
| `416:5067` fichas `Cliente` (call + chat minibuttons) / `Tiempo en rampa` (`25 min`, `Est. ~45m`) | only a flat `tv_cliente` = `Juan Pérez`; no call/chat buttons, no rampa ficha |
| `416:5084` `FLUJO DE TALLER` + pill `En ejecución` + 3 pasos (`Recibido 10:30 AM` / `En Proceso Activo` / `Finalizado Pendiente`) | **entirely absent** |
| `416:5105` `Button/PrimaryIcon` `Marcar Finalizado` | absent |
| `416:5106` `Repuestos en rampa` + pill `2 cargados` + 2 `ListItem/Repuesto` (`Aceite Sintético 5W-30 (4 cuartos)` / `Filtro de Aceite Original`) + `Subtotal repuestos $42.50` + `Agregar Repuesto` | **entirely absent** |
| `416:5121` `Notas del técnico` + note card (`Téc. R. Alvarado`, `10:48 AM`) + `Escribir observación técnica o hallazgo...` + `Guardar Nota` | **entirely absent** |
| `416:5138` `Evidencia y Calidad` + `1 foto cargada` + photo 94x80 + `Cámara` / `Control Final` pills | **entirely absent** |
| BottomNav (Ordenes active) | present in layout tree but screen dies before it can be seen |

The only `T2` content that exists is a generic `Checklist` + `Reportar Avance` button that is **not in the blueprint at all**.

---

## T3 Perfil técnico — FAIL

**Screenshot:** `C:\Users\david\AppData\Local\Temp\s4_T3.png`
**Blueprint:** `t3-perfil.html` (416:5154)

Renders. No crash. BottomNav correct with **Perfil** active. But most blueprint content is missing or substituted.

### Issues

1. **TopAppBar title `Perfil`, blueprint says `Mi Perfil`.** Back arrow + `notifications_unread` bell both absent. → `pits360_top_app_bar.xml`
2. **Identity card wrong.** Blueprint (416:5158) = avatar circle with **`RA` initials**, presence dot, `Roberto Alvarado`, subtitle `Mecánica General y Diagnóstico Computarizado`. App = generic headphone icon in a circle (no initials, no presence dot), `Carlos Mendoza`, `Técnico especialista`.
3. **Missing panel `DATOS PERSONALES Y TURNO` (416:5188)** — entirely absent, including the `Editar` action and all three `ListItem/ProfileRow` rows: `Teléfono corporativo` / `2525-2525` (phone, call), `Correo corporativo` / `r.alvarado@pits360.com` (mail, content_copy), `Turno actual` / `Turno Mañana · 08:00 - 12:00` (schedule).
4. **Missing panel `HERRAMIENTAS Y SISTEMA` (416:5195)** — entirely absent: `Modo offline activo` / `3 registros locales pendientes de sync` (sync + check) and `Soporte técnico interno` / `Contactar al Jefe de Taller en línea` (support_agent + chevron_right).
5. **Missing version line (416:5212):** `Pits360 Técnico v2.4 · Sistema de Taller Industrial`.
6. **Extra content not in blueprint:** `Certificaciones` card (`Toyota Certified Technician`, `Honda Pro First`, `Diagnóstico electrónico`) and `Horario` card (`Lun – Vie 08:00 – 18:00`, `Sábado 09:00 – 14:00`, `Domingo Cerrado`). Neither section exists in `t3-perfil.html`.
7. **Stats block diverges.** Blueprint `416:5169` = 3 bare stat tiles, each with a leading icon and a small uppercase kicker: `check_circle` + `TOTAL` + `142` + `Completadas`; `engineering` + `HOY` + `3` + `En Taller`; `star` + `/ 5.0` + `4.8` + `Calificación`. App wraps them in a `Estadísticas` header card (no such header in blueprint) with different values/labels: `127` / `OT completadas`, `4.8` / `Rating`, `2 años` / `Tiempo`, and **no icons at all**.
   → `res/values/strings.xml` (`tecnico_perfil_stat_*`), `fragment_tecnico_perfil.xml`

### Verified OK
- BottomNav present, 3 tabs, correct glyphs and labels; **Perfil** has the active pill + bold label.
- `Cerrar sesión` button present with `logout` icon and red outline, full width, not cut. Casing differs from blueprint (`Cerrar sesión` vs `Cerrar Sesión`) — cosmetic.
- Cards render cleanly, no overlapping/clipped text.

---

## Tab "Taller" (`t2_taller`) — PLACEHOLDER (as designed)

**Screenshot:** `C:\Users\david\AppData\Local\Temp\s4_taller.png`

- Snackbar **`Modulo Taller proximamente`** shown verbatim ✅
- **No navigation away** — stays on the same screen ✅
- **No crash** ✅
- Source confirms intent: `MainActivity.java:84-85` → `if (itemId == R.id.t2_taller) { Snackbar.make(bottomNav, "Modulo Taller proximamente", LENGTH_SHORT).show(); }`
- Classified **PLACEHOLDER, not FAIL**.

Minor: the Snackbar is anchored to the BottomNav and **covers the three tab labels** (`Ordenes` / `Taller` / `Perfil`) while visible. Cosmetic only.

---

## Back-stack check — FAIL

| Step | Expected | Observed |
|---|---|---|
| T2 (detalle OT) → BACK ×1 | return to T1 | **Impossible — T2 crashes before it can be tested.** Blocked by the T2 crash. |
| Perfil → tap Órdenes → BACK | land on Perfil | **Stayed on Órdenes** |
| Órdenes → BACK again | exit app (or previous tab) | **Stayed on Órdenes again — BACK is a no-op** |

`grep` over `app/src/main` finds **no `OnBackPressed` / `addCallback` handler anywhere**. The técnico bottom-nav tab switch (`MainActivity.java:129`, `if (itemId == R.id.t1_ordenes || R.id.t2_taller || R.id.t3_perfil)`) does not `popUpTo`/`restoreState`, so every tab tap grows the back stack while BACK never returns anywhere — and the user cannot even leave the app with BACK.

**Likely file:** `app/src/main/java/com/dramos/pits360/MainActivity.java` (tab `setupWithNavController` options missing `popUpTo(nav_graph, R.id.tec_ordenes) { saveState = true }` + `restoreState = true`, or `launchSingleTop`), and/or `res/navigation/*tecnico*.xml`.

---

## Totals

**2 pass / 3 fail** (3 screens reviewed: 0 pass, 3 fail) + 1 placeholder (Taller) + 1 navigation FAIL.

- Screens PASS: **0 / 3**
- Screens FAIL: **3 / 3** (T1 fidelity, T2 crash, T3 fidelity)
- Placeholder (expected, not a defect): Tab `Taller`
- Additional FAIL: back-stack handling

---

## Prioritized issue list

| # | Prio | Screen | Problem | Likely file |
|---|---|---|---|---|
| 1 | **P0** | T2 | `ClassCastException` on open — `simple_list_item_1` root cast to `CheckBox`. Screen unreachable, kills the app. Deterministic. | `ui/tecnico/TecnicoDetalleOtFragment.java:99` (cast); needs a real checkbox item layout in `res/layout/` |
| 2 | **P0** | all | No BACK handling. BACK is a no-op on the técnico tabs; cannot return T2→T1, cannot leave Perfil/Órdenes, stack grows unbounded on tab switches. | `MainActivity.java` (tab nav options), `res/navigation/*tecnico*` |
| 3 | **P1** | T2 | Blueprint sections missing entirely: `FLUJO DE TALLER` + `Marcar Finalizado`, `Repuestos en rampa` (+2 items, subtotal, `Agregar Repuesto`), `Notas del técnico` (+ `Guardar Nota`), `Evidencia y Calidad`, `Chip/Plate`, `PRIORIDAD ALTA`, `Servicio principal`, `Cliente` call/chat, `Tiempo en rampa`. | `res/layout/fragment_tecnico_detalle_ot.xml` (+ `TecnicoDetalleOtFragment.java`) |
| 4 | **P1** | T1 | `JORNADA DE HOY` block missing wholesale (`Eficiencia: 94%` + 4 counters). | `res/layout/fragment_tecnico_ordenes.xml` |
| 5 | **P1** | T3 | `DATOS PERSONALES Y TURNO` panel + `Editar` + 3 ProfileRows missing; `HERRAMIENTAS Y SISTEMA` panel missing; version line missing. | `res/layout/fragment_tecnico_perfil.xml` |
| 6 | **P2** | T1 | Filters rebuilt as 3 underlined `TabLayout` tabs instead of 4 pill chips with status dots + count badges; blueprint `Recibido` filter lost. | `res/layout/fragment_tecnico_ordenes.xml` |
| 7 | **P2** | T1 | Order card anatomy wrong: no plate chip, no service name, no `Ubicación`/`Ingreso`/`Tiempo Est.` strip, no progress bar + `65%`, no footer action button (`Continuar Trabajo` / `Iniciar Inspección` / `Ver hoja`), no 4px status band. Only 3 cards instead of 4. | `res/layout/item_orden_tecnico.xml`, `ui/tecnico/adapter/TecnicoOrdenAdapter.java` |
| 8 | **P2** | T1/T2/T3 | TopAppBar: missing leading `arrow_back_ios_new` and trailing `notifications_unread` on every técnico screen. | `res/layout/pits360_top_app_bar.xml` |
| 9 | **P3** | T1/T3 | TopAppBar titles wrong: `Órdenes` → `Mis Ordenes`; `Perfil` → `Mi Perfil`. | `res/values/strings.xml` |
| 10 | **P3** | T1 | Blueprint order data absent — `OT-4892/4895/4889/4898`, Toyota Hilux / Nissan Frontier / Hyundai Tucson / Ford Ranger Raptor vs shipped `ORD-001/002/003`, Corolla / Civic / Corolla. | `data/fake/FakeOrdenRepository.java` |
| 11 | **P3** | T3 | Identity + stats content diverges: `Carlos Mendoza`/`Técnico especialista` vs `Roberto Alvarado`/`Mecánica General y Diagnóstico Computarizado`; initials `RA` + presence dot missing; stats `127 OT completadas` / `2 años Tiempo` vs blueprint `142 Completadas` / `3 En Taller` / `4.8 Calificación`, stat icons missing, extra `Estadísticas` header. | `res/values/strings.xml` (`tecnico_perfil_*`), `res/layout/fragment_tecnico_perfil.xml` |
| 12 | **P3** | T3 | Non-blueprint sections shipped: `Certificaciones` and `Horario` cards. | `res/layout/fragment_tecnico_perfil.xml` |
| 13 | **P3** | Taller | Snackbar overlaps/occludes the three BottomNav labels while on screen. | `MainActivity.java:85` (anchor to a parent view instead of `bottomNav`) |
| 14 | **P3** | T1 | Card fill uses a blue/lavender tint; blueprint `Card/OrderTicket` is `--color/bg/surface` white + 1px `--color/border/default`, radius 12. | `res/layout/item_orden_tecnico.xml` |

**Bottom line:** the técnico role is not shippable. One deterministic P0 crash makes the entire Detalle-OT flow (T2) unreachable, and a second P0 makes system BACK inert across all three técnico tabs. Separately, all three screens diverge substantially from their Figma blueprints — the implemented screens look like a generic order-tracking UI rather than the técnico-specific `t1/t2/t3` designs.