# Task F5.1–F5.4 — Admin Screens Report

## Status: DONE

## Summary

Implemented 4 Admin screens for Pits360 Android app (Java/XML, `com.dramos.pits360`):

1. **F5.1** — `DashboardAdminFragment`: KPI grid 2×2 (ConstraintLayout, `layout_constraintWidth_percent="0.5"`), próximas citas RecyclerView
2. **F5.2** — `SolicitudesFragment`: lista solicitudes con cards, chips filtro, aprobar/rechazar con Snackbar
3. **F5.3** — `OrdenesAdminFragment`: buscador EditText + 4 chips filtro + RecyclerView reutilizando `item_orden.xml`
4. **F5.4** — `DetalleOtAdminFragment`: header OT, info cliente/vehículo/taller, timeline 4 pasos, asignar técnico (AlertDialog), cambiar estado (4 botones)

## Files Created

### Java (`app/src/main/java/com/dramos/pits360/ui/admin/`)
- `DashboardAdminFragment.java`
- `SolicitudesFragment.java` (con `Solicitud` model + `SolicitudAdapter` internos)
- `OrdenesAdminFragment.java`
- `DetalleOtAdminFragment.java`
- `adapter/CitaAdminAdapter.java`
- `adapter/OrdenAdminAdapter.java`

### Layouts (`app/src/main/res/layout/`)
- `fragment_dashboard_admin.xml`
- `fragment_solicitudes.xml`
- `fragment_ordenes_admin.xml`
- `fragment_detalle_ot_admin.xml`
- `item_cita_admin.xml`
- `item_solicitud.xml`

## Files Modified

- `app/src/main/res/values/strings.xml` — +50 strings admin (D1–D4)
- `app/src/main/res/navigation/nav_graph.xml` — 4 fragments + 6 actions + 1 argument
- `app/src/main/java/com/dramos/pits360/MainActivity.java` — BottomNav admin wiring (5 tabs, d6/d7 Snackbar "próximamente")
- `app/src/main/java/com/dramos/pits360/ui/role/RoleFragment.java` — rama `"admin"` → `dashboardAdminFragment`
- `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java` — email contiene "admin" → rol admin

## Architecture

- **Adapters**: `CitaAdminAdapter`, `OrdenAdminAdapter` en `ui/admin/adapter/`
- **Navigation**: `nav_graph.xml` — `dashboardAdminFragment` (start admin), `solicitudesFragment`, `ordenesAdminFragment`, `detalleOtAdminFragment` (arg `ordenId`)
- **BottomNav**: `bottom_nav_admin.xml` (5 items) — d1_dashboard, d2_solicitudes, d3_ordenes, d6_catalogo, d7_configuracion
- **Data**: Mock data desde `FakeCitaRepository` / `FakeOrdenRepository` (F1.5)
- **KPI grid**: ConstraintLayout con `layout_constraintWidth_percent="0.5"` por card
- **Timeline**: LinearLayout vertical con Views (dots + conectores 2dp)

## Build Verification

```
.\gradlew.bat assembleDebug --no-daemon -q
```
**Result**: BUILD SUCCESSFUL (0 errors, 0 warnings)

## Notes

- `item_orden.xml` reutilizado para lista OT admin (mismo layout que cliente)
- Técnicos mock: Carlos Mendoza, Ana García, Luis Torres, María López
- Estados mock: Pendiente, En progreso, Completada, Entregada
- Login mock: email con "admin" → rol admin → DashboardAdminFragment
