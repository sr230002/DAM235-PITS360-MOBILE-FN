# Screen Review 5 — Admin screens (D1–D7) vs blueprints

- App: Pits360 `com.dramos.pits360` on emulator-5554 (1344x2992, 3x)
- Blueprints: `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\04-admin\`
- Login: admin@test.com / 123456 → routed to `dashboardAdminFragment` (D1)
- Bottom nav verified on all screens: 5 tabs (Inicio / Solicitudes / Ordenes / Catalog. / Config.), correct active tab per screen, correct icons (`menu/bottom_nav_admin.xml`)
- Crashes: none (`logcat -d | Select-String "FATAL|AndroidRuntime"` clean; only uiautomator's own runtime entries)
- BACK from D4 detail returns to D3 list ✓

## D1 Dashboard — FAIL
Screenshot: `s5_1.png` (temp)

Present: TopAppBar "Bienvenido", 4 KPI cards (OTs Pendientes 5 / 2 en proceso; Citas de Hoy 8 / 3 completadas; Alertas de Capacidad 2 + "Atención" chip; Ingresos del Mes $4,250 / +14% vs meta), "Próximas citas de hoy" + "Ver todas (8)", 3 cita rows, BottomNav active=Inicio.

Issues:
1. **KPI sub-text clipped** — "2 en proceso", "3 completadas", "+14% vs meta" half-cut at card bottom. Card `layout_height="110dp"` too small for content (blueprint 118dp). File: `app/src/main/res/layout/fragment_dashboard_admin.xml` (kpi_* height 110dp, lines 42/116/189/258).
2. **Cita row: cliente shows placa** — rows render "ABC-123 ABC-123" (placa twice, no cliente nombre). File: `app/src/main/java/com/dramos/pits360/ui/admin/adapter/CitaAdminAdapter.java` line 37 binds `vehiculo.placa` into `tv_cliente`.
3. **Cita row: servicio shows taller** — "Taller Central" instead of service name. Same file, line 42 binds `taller.nombre` into `tv_servicio`.
4. **Cita row: bahía hardcoded** — every row "Bahía 02". Same file, line 44.
5. **Top bar: no notification bell** — blueprint shows `notifications_unread` at right on all screens; `pits360_top_app_bar.xml` has no menu/actions. Systemic (all screens).
6. **"Ver todas (8)" dead link** — tap stays on dashboard; no navigation wired.

## D2 Solicitudes — PASS
Screenshot: `s5_2.png`, `s5_2b.png` (temp)

Present: title "Solicitudes de Citas", chips Pendientes (3) active / Aprobadas (12) / Rechazadas (2), banner "3 solicitudes requieren confirmación de horario en el taller.", 3 CitaRequest cards (avatar RS/CA/MA, nombre, +503 teléfono, estado, vehículo, placa, SERVICIO + precio, HORARIO SUGERIDO fecha/hora, Rechazar + Aprobar), BottomNav active=Solicitudes. Verbatim copy matches blueprint.

Interactions: Aprobar works (card → "Aprobada", snackbar). Rechazar present.

Minors:
- Estado rendered as plain colored text; blueprint = pill with dot + border.
- Placa without chip background/border.
- Chip counts static after approve (Pendientes stays (3)).
- No top-bar notification bell (systemic).

## D3 Ordenes — FAIL
Screenshot: `s5_3.png` (temp)

Present: title "Ordenes de Trabajo", search field, 4 filter chips, 3 OT cards with estado pills (En progreso / Completada / Pendiente), "Ver detalle" → navigates to detail ✓, BottomNav active=Ordenes.

Issues:
1. **FAB "Nueva OT desde Cita" MISSING** — `fragment_ordenes_admin.xml` has no FAB at all (blueprint: extended FAB, bottom-right).
2. **Card content missing vs blueprint** — no Cliente row, no large $precio, no servicio icon row, no técnico avatar row, no placa chip. File: `item_orden.xml` (only numero+estado / vehículo·placa / taller / fecha+total+Ver detalle).
3. **OT id format** — "ORD-001" vs blueprint "OT-4892".
4. **Currency** — "S/ 350.00" vs blueprint "$45.00".
5. **Chip counts missing** — blueprint Todas (18) / Recibido (4) / En Proceso (7) / Finalizado (5) / Entregado (2); app chips bare labels, and labels differ (En proceso/Finalizadas/Entregadas vs Recibido/En Proceso/Finalizado/Entregado).
6. **Search placeholder** — "Buscar por número, cliente, placa..." vs blueprint "Buscar por OT, placa o cliente...".
7. No top-bar notification bell (systemic).

## D4 Detalle OT — FAIL
Screenshot: `s5_4.png` (temp)

Present: back arrow + "Detalle de Orden" title, ORD-001 header card (estado pill, fecha), Cliente card (Juan Pérez, vehículo·placa, taller), Timeline de estado (Ingreso/Diagnóstico/Reparación/Entrega with Completado/En curso/Pendiente), Técnico asignado (Carlos Mendoza, Técnico líder, Asignar button), Cambiar estado buttons, BottomNav active=Ordenes. BACK returns ✓.

Issues (blueprint D4 = Vehiculo + Flujo de Taller + Técnico + Repuestos + Financiero + Dock):
1. **Title/back** — "Detalle de Orden" + back arrow vs blueprint "OT-4892" + dehaze/bell, no back.
2. **Vehiculo block missing** — no placa chip, no bahía row ("Bahía Hidráulica Norte • Elevador Principal"), no "Llamar" button.
3. **Flujo de Taller replaced** — app "Timeline de estado" (Ingreso/Diagnóstico/Reparación/Entrega) vs blueprint 4 hitos (Recibido 10:30 AM done / En Proceso 10:45 AM • Activo / Finalizado Por Iniciar / Entregado Pendiente), "Paso 2 de 4" chip, "Estimado: 12:15 PM", and actions "Avanzar a Finalizado" + "Pausar" — all missing.
4. **Repuestos & Insumos block missing** (2 items, $30.00 + $12.50, subtotal $42.50).
5. **Resumen Financiero block missing** (Total OT $57.50, IVA incluido).
6. **Dock missing** — no Cancelar / Registrar Pago buttons → blocks D5.
7. Técnico: "Asignar" vs blueprint "Reasignar"; no "Master" badge.

## D5 Pago sheet (bottom sheet) — FAIL — UNREACHABLE
No screenshot (sheet never displays).

`PagoSheetFragment` (`fragment_pago_sheet.xml` exists: handle, title, total, monto field) is **never instantiated or shown** — grep finds only self-references; no `newInstance()` call, no "Registrar Pago" entry point anywhere in admin UI (D4 Dock missing, see D4 #6). Known-debt "overlay" issue from prior report **cannot be verified** — sheet never opens. File: `app/src/main/java/com/dramos/pits360/ui/admin/PagoSheetFragment.java` (dead code).

## D6 Catalogo — FAIL
Screenshot: `s5_6.png`, `s5_6b.png` (temp)

Present: title "Catálogo", 3 service cards (nombre, descripción, duración, precio, Editar/Eliminar), FAB, BottomNav active=Catalog.

Issues:
1. **Search bar missing** — blueprint "Buscar por servicio, categoría o código...".
2. **Filter chips missing** — blueprint Todos (5) / Express (3) / Diagnósticos (2).
3. **Section headers missing** — blueprint "SERVICIOS EXPRESS" + "Precio Fijo" + "3 items" and "DIAGNÓSTICOS COMPUTARIZADOS" + "Precio Estimado" + "2 items".
4. **"Activo" pill missing** on cards.
5. **Card icon disco missing** (blueprint 44x44 tire_repair icon).
6. **FAB wrong** — square "+" only vs blueprint extended "+ Agregar Servicio"; tap shows snackbar only, no add flow.
7. **Editar/Eliminar as text buttons** vs blueprint icon buttons.
8. Title "Catálogo" vs blueprint "OT-4892" (blueprint reproduces a documented Figma error; app deviates from blueprint copy — flag for designer decision).

## D7 Configuracion — FAIL
Screenshot: `s5_7.png`, `s5_7b.png`, `s5_7c.png` (temp)

Present: "Preferencias" rows (Nombre del taller / Dirección / Teléfono), "Equipo de técnicos" list (3 rows), "Horarios de atención" switches (Lun-Vie / Sáb / Dom), "Guardar cambios" button, BottomNav active=Config.

Issues:
1. **Title** — "Configuración" vs blueprint verbatim "Configuracion de Taller" (no tilde).
2. **Status band missing** — blueprint "ESTADO DEL SISTEMA" + "Abierto / Operativo" badge.
3. **Taller card missing** — photo, "Taller Central Pits360", "Sede  Principal", address, phone, hours, "Editar" button.
4. **Technician rows stripped** — no avatars, no "Bahía NN · Activo" badges, no edit/delete actions; names differ from blueprint (Carlos Mendoza/Ana García/Luis Torres vs Roberto Alvarado/David López/Marcos Guillén).
5. **"Agregar Tecnico" button missing**.
6. **Blueprint preference switches missing** — Notificaciones automáticas a clientes / Asignación inteligente de bahías / Aprobación obligatoria de presupuesto / Modo fuera de línea (Offline sync). Replaced by "Horarios de atención" section (not in blueprint).
7. **Footer missing** — "Términos de servicio y licencias" + "Pits360 Admin v2.4 · Sistema de Taller Industrial".
8. Extra back arrow (blueprint top bar: dehaze + bell, no back).

---

## Totals: 1 pass / 6 fail

PASS: D2. FAIL: D1, D3, D4, D5, D6, D7.

## Prioritized issues

| # | Screen | Problem | Likely file |
|---|--------|---------|-------------|
| 1 | D5 | Pago sheet unreachable — fragment never shown, no entry point (blocks payment flow) | `ui/admin/PagoSheetFragment.java`, `DetalleOtAdminFragment.java`, `fragment_detalle_ot_admin.xml` |
| 2 | D4 | Entire blueprint layout missing (Vehiculo/Flujo/Repuestos/Financiero/Dock); different screen implemented | `fragment_detalle_ot_admin.xml`, `DetalleOtAdminFragment.java` |
| 3 | D3 | FAB "Nueva OT desde Cita" missing; card missing cliente/servicio/técnico rows; wrong id format + currency | `fragment_ordenes_admin.xml`, `item_orden.xml` |
| 4 | D1 | KPI sub-text clipped (110dp card too small) | `fragment_dashboard_admin.xml` |
| 5 | D1 | Cita row binding bugs: cliente=placa, servicio=taller, bahía hardcoded | `ui/admin/adapter/CitaAdminAdapter.java` lines 37/42/44 |
| 6 | D6 | Search, filter chips, section headers, Activo pill, extended FAB all missing | `fragment_catalogo.xml`, `item_servicio_catalogo.xml`, `CatalogoFragment.java` |
| 7 | D7 | Taller card, status band, Agregar Tecnico, 4 preference switches, footer missing; extra Horarios section | `fragment_configuracion.xml`, `ConfiguracionFragment.java` |
| 8 | All | Top-bar notification bell (`notifications_unread`) missing on every screen | `pits360_top_app_bar.xml` |
| 9 | D1 | "Ver todas (8)" dead link | `DashboardAdminFragment.java` |
| 10 | D2 | Chip counts static after approve; estado/placa styling minors | `SolicitudesFragment.java`, `item_solicitud.xml` |

Note: D5 prior-report "overlay" debt unverifiable — sheet never opens (see issue #1).
