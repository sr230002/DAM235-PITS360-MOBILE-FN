# Task F4.1–F4.3 — Técnico Screens Report

## Status: DONE

## Summary
Implemented 3 Técnico screens (Órdenes, Detalle OT, Perfil) with adapter, layouts, nav_graph entries, and BottomNav wiring. Build passes (`assembleDebug`).

## Files Created
- `app/src/main/java/com/dramos/pits360/ui/tecnico/TecnicoOrdenesFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/tecnico/TecnicoDetalleOtFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/tecnico/TecnicoPerfilFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/tecnico/adapter/TecnicoOrdenAdapter.java`
- `app/src/main/res/layout/fragment_tecnico_ordenes.xml`
- `app/src/main/res/layout/fragment_tecnico_detalle_ot.xml`
- `app/src/main/res/layout/fragment_tecnico_perfil.xml`
- `app/src/main/res/layout/item_orden_tecnico.xml`

## Files Modified
- `app/src/main/res/values/strings.xml` — added T1/T2/T3 string resources
- `app/src/main/res/navigation/nav_graph.xml` — added 3 técnico fragments + action
- `app/src/main/java/com/dramos/pits360/MainActivity.java` — técnico BottomNav menu switching + item wiring
- `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java` — passes `rol` arg (mock: email contains "tecnico")
- `app/src/main/java/com/dramos/pits360/ui/role/RoleFragment.java` — routes to técnicoOrdenesFragment when rol=tecnico

## Implementation Notes
- **F4.1**: TabLayout (Todas/En proceso/Finalizadas) + RecyclerView with `TecnicoOrdenAdapter`. Cards show número, prioridad (derived from estado), estado, vehículo, taller, fecha, total. Data from `FakeOrdenRepository`.
- **F4.2**: Toolbar with back, header OT (número/estado/fecha), info cliente/vehículo/taller, 5 CheckBox checklist with progress counter, "Reportar avance" button (Snackbar confirmation). Data from `FakeOrdenRepository.getOrden(ordenId)`.
- **F4.3**: Avatar + nombre + especialidad, 3 stat cards (OT completadas 127, rating 4.8, tiempo 2 años), 3 certificaciones, horario (Lun–Vie/Sáb/Dom), logout button → loginFragment. Stats/certs/horario are hardcoded mock (no repository exists for técnico profile data).
- **BottomNav**: MainActivity now inflates `bottom_nav_tecnico` menu on técnico destinations. `t2_taller` shows "Módulo Taller próximamente" Snackbar (no taller fragment in scope).
- **Entry point**: Login with email containing "tecnico" routes to técnico flow; otherwise cliente flow (unchanged).

## Verification
- `.\gradlew.bat assembleDebug --no-daemon -q` — BUILD SUCCESSFUL, APK generated (14.5 MB).
- No unit/instrumented tests added (consistent with repo state — existing tests are placeholders).

## Concerns
- `t2_taller` BottomNav item is a placeholder (Snackbar) — no técnico taller fragment was in scope.
- Técnico profile stats/certs/horario are hardcoded mock strings in layout; no repository backing.
- Login mock role detection is email-based (contains "tecnico") — acceptable for demo, not production.
