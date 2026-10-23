# Task F3.10–F3.12 Report — Mis Órdenes, Detalle OT, Perfil Cliente

**Status:** DONE
**Date:** 2026-09-27
**Build:** `.\gradlew.bat assembleDebug --no-daemon -q` → SUCCESS (app-debug.apk 14.5 MB)

## What was implemented

### F3.10 — MisOrdenesFragment (C8)
- `MisOrdenesFragment.java` + `fragment_mis_ordenes.xml`: MaterialToolbar "Mis Órdenes", TabLayout (Todas/Activas/Historial) with visibility-toggle filtering (Activas = estado ≠ Completada; Historial = Completada), ProgressBar while loading, empty-state TextView.
- `adapter/OrdenAdapter.java` + `item_orden.xml`: cards with número, chip de estado (color por estado: info/success/warning), vehículo (marca/modelo/año/placa), taller, fecha, total, "Ver detalle" pill.
- Click on card → `action_misOrdenesFragment_to_detalleOtClienteFragment` with `ordenId` arg.
- Data: `FakeOrdenRepository.getOrdenes()` (3 mock OTs).

### F3.11 — DetalleOtClienteFragment (C9)
- `DetalleOtClienteFragment.java` + `fragment_detalle_ot_cliente.xml`: back toolbar, header OT (número/estado/fecha), vehículo card, taller card, timeline vertical (línea + dots: Ingreso → Diagnóstico → Reparación → Entrega, 2 primeros completados, 3º en curso, 4º pendiente), repuestos table (aceite + filtro), técnicos (Carlos Mendoza), pagos (subtotal/IGV/total/método/estado "Pagado").
- Loads via `FakeOrdenRepository.getOrden(ordenId)`; estado chip re-colors from OT data. Repuestos/técnicos/pagos are static mock (no model/repository exists yet for them).

### F3.12 — PerfilClienteFragment (C10)
- `PerfilClienteFragment.java` + `fragment_perfil_cliente.xml`: avatar + nombre + email (from `FakeAuthRepository.login()`), datos personales card (nombre/email/teléfono), vehículos registrados (rows inflated from `FakeVehiculoRepository.getVehiculos()` into `container_vehiculos` using new `item_vehiculo_row.xml`), preferencias (MaterialSwitch notificaciones), cerrar sesión button → navigates to `loginFragment`.

### Wiring
- `nav_graph.xml`: added `misOrdenesFragment` (+action to detalle), `detalleOtClienteFragment` (arg `ordenId`), `perfilClienteFragment`; added `action_homeFragment_to_misOrdenesFragment`.
- `MainActivity.java`: BottomNav visible on all 5 destinations; `c8_mis_ordenes` → misOrdenesFragment, `c10_perfil` → perfilClienteFragment; detalleOt maps to Citas tab.
- `HomeFragment.java`: quick-access "Mis órdenes" (`acceso_ordenes`) now navigates to misOrdenesFragment.
- `strings.xml`: added C8/C9/C10 string sections (~45 strings).

## Files changed
- New: `MisOrdenesFragment.java`, `DetalleOtClienteFragment.java`, `PerfilClienteFragment.java`, `adapter/OrdenAdapter.java`
- New layouts: `fragment_mis_ordenes.xml`, `fragment_detalle_ot_cliente.xml`, `fragment_perfil_cliente.xml`, `item_orden.xml`, `item_vehiculo_row.xml`
- Modified: `nav_graph.xml`, `MainActivity.java`, `HomeFragment.java`, `strings.xml`

## Concerns / notes
- Repuestos, técnicos y pagos en F3.11 are static mock in XML — no model/repository exists for them yet (expected per brief; later tasks will add them).
- Timeline in F3.11 is static (matches "En progreso" OT); does not yet adapt to other estados.
- Logout navigates to loginFragment without clearing backstack explicitly (no nav action defined; direct destination navigation used).
- No new dependencies needed — RecyclerView/TabLayout/MaterialSwitch all present in material 1.14.0.
