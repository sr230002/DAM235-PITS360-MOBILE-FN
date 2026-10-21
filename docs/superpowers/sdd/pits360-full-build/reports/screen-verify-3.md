# Screen Verify 3 — Técnico (03-tecnico)

Date: 2026-10-03 · Device: emulator-5554, 1344x2992, 3x
Account: `tecnico@test.com` / `123456`
Blueprints: `pits360-v2-space/figma/html/screens/03-tecnico/{t1-ordenes,t2-detalle-ot,t3-perfil}.html`

## T1 — Órdenes — FAIL

Screenshot: `%TEMP%\sv3_T1a.png`, `%TEMP%\sv3_T1b.png`, `%TEMP%\sv3_T1_filtF.png`, `%TEMP%\sv3_after_crash.png`

PASS
- TopAppBar title `Mis Ordenes`, back arrow (`Volver`) + `btn_notifications` (notifications_unread). Blueprint 416:5018.
- `JORNADA DE HOY` block + `Eficiencia: 94%` pill + 4 counters (`4 Asignadas` / `1 En proceso` / `1 Pendiente` / `2 Completas`). Blueprint 416:5020-5040. Copy verbatim.
- 4 pill filters rendered with status dot + count: `Todas 4`, `En Proceso (1)`, `Recibido (1)`, `Finalizado (2)`. Blueprint 416:5041.
- Order card anatomy all present: status band (`banda`), OT id, priority chip (`Alta`/`Media`/`Baja` with glyph), plate chip, service name, 3-col data strip (Ubicación / Ingreso / Tiempo Est.), progress bar + `65%`, footer time, action button (`Continuar Trabajo` / `Ver hoja` / `Iniciar Inspección`).

FAIL 1 — filter tap crashes the app (blocker). Any of the 4 pills → `FATAL EXCEPTION`, app dies to launcher. Reproduced 3x (Todas, Finalizado, Finalizado).
```
E AndroidRuntime: FATAL EXCEPTION: main
java.lang.ClassCastException: android.view.View cannot be cast to android.widget.TextView
    at com.dramos.pits360.ui.tecnico.TecnicoOrdenesFragment.estiloFiltro(TecnicoOrdenesFragment.java:114)
    at com.dramos.pits360.ui.tecnico.TecnicoOrdenesFragment.seleccionarFiltro(TecnicoOrdenesFragment.java:99)
    at ...lambda$onViewCreated$2...(TecnicoOrdenesFragment.java:65)
```
Root cause: `estiloFiltro` does `TextView hijo = (TextView) pill.getChildAt(i);` BEFORE the `instanceof` guard, but `filtro_en_proceso` / `filtro_recibido` / `filtro_finalizado` (fragment_tecnico_ordenes.xml:272, 308, 344) have the 8dp status `View` dot as child 0. Casting it throws. `seleccionarFiltro` line 98-101 restyles all four pills, so even tapping `Todas` crashes.

FAIL 2 — OT id format. Blueprint 416:5043-5046 uses `OT-4892`, `OT-4895`, `OT-4889`, `OT-4898`. App renders `ORD-001`, `ORD-002`, `ORD-003` (matches `FakeOrdenRepository:20-26`, not the blueprint).

FAIL 3 — only 3 cards, blueprint has 4. JORNADA counters say `4 Asignadas` and `Todas 4` but the repository seeds 3 orders → count/row mismatch, visible contradiction on the same screen.

FAIL 4 — vehicle copy off-blueprint. Blueprint card A: `Toyota Hilux 2022 · 72,450 km`; app card 1: `Toyota Corolla 2020 · 45,000 km`. Blueprint card B: `Nissan Frontier 2021` / `OT-4895`; app card 2: `Honda Civic 2019 · 62,000 km` / `ORD-002`. Blueprint card C (416:5045): `Hyundai Tucson 2020`; app: same Honda Civic row reused as Finalizado.

FAIL 5 — 4th card missing entirely (blueprint 416:5046, `OT-4898` Ford Ranger Raptor 2023, `KTL-904`, `Chequeo Sistema Eléctrico y Batería`, priority Alta despite inherited Media glyph — the documented "error 2" reuse case). No equivalent row exists.

FAIL 6 (minor) — `Finalizado (2)` pill is clipped at the right screen edge. Blueprint 416:5041 is a 374px row that fits; the app row is `wrap_content` in a HorizontalScrollView that overflows, so the trailing `(2)` and pill right edge are cut. Blueprint comment at line 49 of the HTML already flags the width arithmetic.

## T2 — Detalle OT — FAIL

Screenshots: `%TEMP%\sv3_T2b.png` (top), `%TEMP%\sv3_T2c.png` (notas/evidencia/checklist), `%TEMP%\sv3_T2e.png`

PASS
- No ClassCastException on entry. The T2 crash from the prior wave is gone. All sections render.
- Toolbar title = order id (blueprint 416:5050 expects the order number).
- Vehículo card: photo slot, plate chip `ABC-123`, `PRIORIDAD ALTA` chip. Blueprint 416:5052-5059.
- `Servicio principal` + `Cambio de Aceite Sintético y Filtro`. Blueprint 416:5062-5066.
- Cliente ficha `Carlos Méndez` + call + chat minibuttons. Blueprint 416:5069-5076.
- `Tiempo en rampa` `25 min` + `Est. ~45m`. Blueprint 416:5078-5083.
- `FLUJO DE TALLER` + `En ejecución` pill + 3 steps (`Recibido 10:30 AM` / `En Proceso Activo` / `Finalizado Pendiente`) + `Marcar Finalizado`. Blueprint 416:5084-5105.
- `Repuestos en rampa` `2 cargados`, `Aceite Sintético 5W-30 (4 cuartos)` / `OEM Toyota Castrol Tech` / `$30.00`, `Filtro de Aceite Original` / `OEM #90915-YZZD2` / `$12.50`, `Subtotal repuestos $42.50`, `Agregar Repuesto`. Blueprint 416:5106-5120 — verbatim.
- `Notas del técnico` note card (`Téc. R. Alvarado`, `10:48 AM`, full inspection paragraph) + `et_nota` placeholder + `Guardar Nota`. Blueprint 416:5121-5137.
- `Evidencia y Calidad` `1 foto cargada` + photo slot + `Cámara` + `Control Final`. Blueprint 416:5138-5152.
- `Reportar avance` present and functional: tapping a checklist row moved `0/5 tareas completadas` → `1/5 tareas completadas`.
- BACK → T1 returns to `Mis Ordenes` with intact list.

FAIL 1 — vehicle copy off-blueprint. Blueprint 416:5056 `Toyota Hilux 2022`; app `Toyota Corolla 2020`. Same root cause as T1 (shared fake repository, not blueprint seed data).

FAIL 2 — toolbar title `ORD-001`, blueprint 416:5050 `OT-4892`.

FAIL 3 — checklist rows are `android.widget.CheckBox`, not MaterialCheckBox. uiautomator class dump: `Diagnóstico inicial | android.widget.CheckBox | [90,1593][1254,1737]`. Spec requires MaterialCheckBox for the M3 checkbox styling; the rendered boxes are unstyled square outlines (see `sv3_T2c.png`).

FAIL 4 (minor) — both image slots (`t2` vehicle photo, `Evidencia` thumbnail) render the generic car icon placeholder instead of the blueprint `photo-garage-hilux-2.png` fill. content-desc is correct, pixels are not.

## T3 — Perfil — PASS

Screenshot: `%TEMP%\sv3_T3.png`

Blueprint-faithful, no deltas found.
- Title `Mi Perfil`, back + bell. 416:5156.
- Avatar `RA` + green online dot + `Roberto Alvarado` + `Mecánica General y Diagnóstico Computarizado`. 416:5162-5168.
- 3 stat tiles: `TOTAL 142 Completadas`, `HOY 3 En Taller`, `/ 5.0  4.8 Calificación`. 416:5172-5187.
- `DATOS PERSONALES Y TURNO` + `Editar`, 3 rows: `Teléfono corporativo 2525-2525` (call glyph), `Correo corporativo r.alvarado@pits360.com` (copy glyph), `Turno actual Turno Mañana · 08:00 - 12:00` (schedule glyph). 416:5190-5194.
- `HERRAMIENTAS Y SISTEMA`: `Modo offline activo` / `3 registros locales pendientes de sync` (sync + check), `Soporte técnico interno` / `Contactar al Jefe de Taller en línea` (support_agent + chevron). 416:5196-5210.
- NO Certificaciones card, NO Horario card. Correct.
- `Cerrar Sesión` (red outline, logout glyph). 416:5211.
- Version line `Pits360 Técnico v2.4 · Sistema de Taller Industrial`. 416:5212.
- BottomNav `Ordenes` / `Taller` / `Perfil` with Perfil active. 416:5213.

## Tab Taller — PASS (placeholder)

Screenshot: `%TEMP%\sv3_T4.png`
Tapping `Taller` shows Snackbar `Modulo Taller proximamente` and stays on the current screen (Mi Perfil). Matches the declared placeholder. Not counted as a defect.

## Back-stack — PASS

- T2 BACK → T1 (`Mis Ordenes`, list intact).
- T1 BACK → exits to launcher (`mCurrentFocus=...nexuslauncher`). Login stack cleared, as expected.

---

totals: 3 pass / 2 fail

## Remaining issues, prioritized

1. **BLOCKER — T1 filter pills crash the app.** `TecnicoOrdenesFragment.estiloFiltro` line 114 casts `pill.getChildAt(i)` to `TextView` before the `instanceof TextView` check, and the three non-`Todas` pills have a `View` dot as child 0. Every pill tap kills the process. Fix: move the cast inside the `instanceof` branch (`TextView hijo = pill.getChildAt(i) instanceof TextView ? (TextView) pill.getChildAt(i) : null;` or restructure to skip non-TextViews). This is the same class of bug that was reported as fixed in T2 — it just moved to T1.
2. **Fake repository does not match the blueprint seed data.** `FakeOrdenRepository` seeds 3 orders with ids `ORD-00x` and vehicles Corolla/Civic. Blueprint needs 4 orders `OT-4892` (Toyota Hilux 2022, En Proceso), `OT-4895` (Nissan Frontier 2021, Recibido), `OT-4889` (Hyundai Tucson 2020, Finalizado), `OT-4898` (Ford Ranger Raptor 2023, Recibido). Fixing this resolves T1 FAIL 2/3/4/5 and T2 FAIL 1/2 in one change, and makes the `4 Asignadas` / `Todas 4` counters truthful.
3. **Checklist uses platform `CheckBox`, not MaterialCheckBox.** Swap in `com.google.android.material.checkbox.MaterialCheckBox` in `fragment_tecnico_detalle_ot.xml` (`container_checklist`).
4. **Filter row overflows the viewport.** `Finalizado (2)` clipped at the right edge. Row is `wrap_content` inside a HorizontalScrollView that exceeds the 374px blueprint budget; needs the blueprint's fixed widths (`t1-filtro-on` 82 / a 124 / b 109 / c 119 + 3×8 gaps).
5. **Image slots are icon placeholders.** Vehicle photo (416:5054) and evidence thumbnail (416:5145) need the real `photo-garage-hilux-2.png` drawable instead of the generic car vector.
