# Screen Review 3 — Pits360 (C5, C6, C7a-c, C8, C9, C10, C3 re-check, C4 re-check)

Date: 2026-10-03 · Emulator: emulator-5554 (1344x2992, 3x) · App: com.dramos.pits360 (fresh install)
Login: cliente@test.com / 123456 · Blueprints: `DAM235-PITS360\pits360-v2-space\figma\html\screens\02-cliente\`
Screenshots: this folder (`s3_*.png`). No FATAL/AndroidRuntime crashes in logcat during the whole session.

## Previously-blocked flows — verification

| Flow | Was blocked | Now |
|---|---|---|
| C6 tab switch bounced detail screen | YES (bottom-nav tab switch popped detail) | **FIXED** — tapping "Taller Central" card opens detail and STAYS; BottomNav visible, "Talleres" active |
| C7a "Agendar cita" → reserva paso 1 | YES (unreachable) | **FIXED** — C6 scroll → "Agendar cita" reaches C7a |
| C7b / C7c step navigation | YES | **WORKING** — Siguiente advances paso 1→2→3 with no validation block |
| C7c "Confirmar" → snackbar + Home | unverified | **WORKING** — snackbar "Cita confirmada con exito" visible AND lands on Home (s3_c7c_confirm.png) |
| Back-stack: Inicio → Citas → BACK → Inicio | YES (stuck/duplicated) | **FIXED** — one BACK press lands on Inicio ("Bienvenido") |
| C3 vehicle detail missing BottomNav | YES (Garaje active tab missing) | **FIXED** — detail shows BottomNav, `c2_garaje` selected=true |
| C4 "Añadir vehículo" InflateException crash | YES | **FIXED** — C4 opens, no crash, form renders |

## C5 Directorio — FAIL

Screenshot: `s3_c5.png` · BottomNav: "Talleres" active ✓ · Sections: buscador, filtros, resultados, cards ✓

Issues:
1. **Card layout / empty region**: app card shows a large wrench icon with a big empty gap between icon and title; blueprint card is compact (badges row → identity → metrics → actions, no big icon). (item_taller layout)
2. **Chips copy**: app "Zona" / "Todos" / "Especialidad" vs blueprint "San Salvador" (location icon + dropdown arrow) / "Todos" / "Mecánica General".
3. **Resultados header**: app "Resultados" vs blueprint "Talleres certificados cerca de ti" + subtitle "Con disponibilidad para hoy". "3 disponibles" ✓.
4. **Card content**: app "Taller Central" / "Taller Norte" vs blueprint 3 identical "Taller Central Pits360" cards; app chips "Certificado"+"Garantía" vs blueprint "Abierto ahora"+"Certificado Pits360"; rating 4.5/4.2 vs 4.9 (128); no address/description line; no "~8 min" metric; brújula icon is a car vs blueprint `directions`.
5. **Buscador placeholder**: app "Buscar por nombre, zona..." vs blueprint "Buscar por nombre o zona...".
6. **TopAppBar**: blueprint has `notifications_unread` trail icon; app omits it.
7. **BottomNav label**: app "Talleres" vs blueprint "Taller" on this screen (blueprint note: 4th tab is "Taller" here, "Talleres" elsewhere).

## C6 Detalle taller — PASS

Screenshot: `s3_c6.png` · **Fix verified: stays on detail, BottomNav visible, "Talleres" active ✓**

Issues (copy/fidelity, sections all present):
1. Description: app "Taller especializado en mantenimiento automotriz con certificación oficial y garantía PitsCare 360." vs blueprint "Mecánica General y Diagnóstico Computarizado".
2. Rating: app "4.9 · 128 reseñas" vs blueprint "4.9 (128 reseñas verificadas) • Nivel Oro".
3. Status band: app "Abierto ahora / Certificado / Garantía" vs blueprint "Abierto ahora / Certificado Pits360 / Garantía 90 días".
4. Photo area: placeholder wrench vs blueprint photo + "1/8 Fotos" chip; app chips "Galería"/"Disponible" vs blueprint "1/8 Fotos"/"Disponible Hoy".
5. Servicios: app header "Servicios" vs blueprint "Servicios y Tarifas" + "Precios transparentes y diagnósticos homologados"; group titles "Express — Precio fijo"/"Diagnóstico — Estimado" vs "SERVICIOS EXPRESS (PRECIO FIJO)"/"DIAGNÓSTICO COMPUTARIZADO (ESTIMADO)"; service names/prices/durations differ (Alineación $35.00·60→45 min vs $25.00·~40 min; Revisión electrónica $30.00 vs $20.00 "Desde").
6. Horarios: app "Horarios" vs blueprint "Horarios de Atención"; Sábado 09:00–14:00 vs 08:00–13:00; no "Horario corrido" pill.
7. Ubicación: app "Av. Principal 123, San Isidro" + "Ver en mapa" vs blueprint "Av. Roosevelt Norte #1420, San Salvador" + nota + Google Maps/Waze buttons.
8. Dudas: app "¿Dudas?" / "Contacta al taller directamente" vs blueprint "¿Dudas antes de agendar?" / "Comunícate por WhatsApp con el jefe de taller." / "Consultar".
9. CTA "Agendar cita" ✓ but blueprint note "Cancelación gratuita hasta 2h antes" missing.

## C7a Reserva paso 1 — PASS

Screenshot: `s3_c7a.png` · **Fix verified: reachable from C6 "Agendar cita" ✓** · BottomNav visible, Talleres active ✓

Issues:
1. **Visual bug**: "+ Añadir vehículo" button renders "+ + Añadir vehículo" (icon "+" plus text starting with "+"). Blueprint: "Añadir otro vehículo" with add_circle icon.
2. Section header: app "Selecciona servicios" vs blueprint "2. Selecciona el servicio" + "Precios transparentes y repuestos homologados".
3. Vehicles: app Toyota Corolla/Honda Civic/Chevrolet Spark vs blueprint Volkswagen Amarok 2021 ("Al día" pill, 45,120 km).
4. Services: app "Cambio de aceite $45.00·60 min / Alineación $35.00·45 min / Balanceo $25.00·30 min" vs blueprint "Cambio de Aceite Sintético y Filtro $45.00 ~45 min (Precio fijo) / Alineación y Balanceo Láser $30.00 ~40 min / Diagnóstico de Motor OBD-II $25.00 ~30 min (Scanner Pro)". No radio/selection state visible on app cards.
5. Garantía strip: app "Garantía PitsCare 360 incluida" vs blueprint "Garantía Pits360: Todos los servicios cuentan con respaldo de 90 días o 5,000 km."
6. Total: app "Total $0.00" vs blueprint "TOTAL ESTIMADO $45.00 IVA inc." (blueprint pre-selects first service).

## C7b Reserva paso 2 — PASS

Screenshot: `s3_c7b.png` · Reached via Siguiente (no validation block) · BottomNav visible, Talleres active ✓

Issues:
1. Missing blueprint "Pasos" header ("Taller Central Pits360", "Paso 2 de 3", progress bar, step labels "1. Vehículo y Servicio / 2. Fecha y Horario / 3. Confirmación"); app stepper is dots-only.
2. Missing resumen card (vehicle + service + "Cambiar" link).
3. Calendar: app "Octubre 2026" (current month — acceptable) but no day-letter row, no "Días hábiles disponibles" subtitle, no month chevrons, no "Fecha seleccionada:" footer.
4. Time slots: app 08:00/09:00/10:30/12:00/02:00/04:00 PM vs blueprint 08:00/09:00/10:30 (selected)/11:00 AM (Lleno)/02:00/03:30 PM — no "Lleno" states, no subtitle "Turnos en Taller Central para servicio rápido (~45 min)", no "Llegar 10 minutos antes" note.
5. Total $0.00 vs blueprint $45.00 IVA inc.

## C7c Reserva paso 3 — PASS

Screenshot: `s3_c7c.png`, `s3_c7c_confirm.png` · **Confirm verified: snackbar "Cita confirmada con exito" ✓ + lands on Home ✓** · BottomNav visible, Talleres active ✓

Issues:
1. Missing blueprint confirmation band ("¡Tu cita quedará reservada al instante!" + "Sin pago anticipado...").
2. Missing "Desglose de Costos Transparentes" ($30 + $15 + IVA incluido = $45.00, "Total a pagar en taller").
3. Missing "Notas adicionales para el mecánico" field and "Acepto" checkbox card.
4. **Total inconsistency**: "Total a pagar $0.00" although summary shows "Cambio de aceite" ($45.00 in C6/C7a) — total never aggregates selections.
5. Summary fields simplified vs blueprint (no taller rating/direction, no plate chip, no service desc, no "Tiempo estimado en rampa").

## C8 Mis órdenes — PASS

Screenshot: `s3_c8.png` · BottomNav "Citas" active ✓ · **Back-stack verified: Inicio → Citas → BACK → Inicio ✓**

Issues:
1. Filter tabs: app "Todas / Activas / Historial" vs blueprint chips "Todas (4) / En Proceso (1) / Recibido (1) / Finalizado (2)".
2. Missing header card ("3 órdenes registradas" + "1 activa en taller hoy" + "Agendar" link).
3. Missing FAB "Nueva Cita" and Card/Ayuda ("¿Dudas con tu orden?" + "Contactar").
4. Order cards: app ORD-001..003 with vehicle/taller/fecha/total S/ vs blueprint OT-4892/4877/4801 with service name, progress bar ("Avance del servicio 65%"), delivery estimates. No progress bar in app cards.

## C9 Detalle OT — PASS

Screenshot: `s3_c9.png` · **ActiveTab = "Citas" ✓, BottomNav visible ✓**

Issues:
1. Missing blueprint sections: notificación del técnico (firma + nota), evidencia fotográfica, Desglose (3 líneas + "Total a pagar en taller"), Card/Ayuda + "Contactar".
2. App shows different (valid) sections: Información del vehículo, Taller, Timeline de estado (Ingreso/Diagnóstico/Reparación/Entrega), Repuestos, Técnicos asignados. Timeline ✓ matches blueprint structure.

## C10 Perfil — PASS

Screenshot: `s3_c10.png` · BottomNav "Perfil" active ✓

Issues:
1. Title: app "Perfil" vs blueprint "Mi Perfil" (+ back arrow + settings icon).
2. Hero: app avatar+name+email vs blueprint avatar "CM" + "Activo" badge + stats (Visitas 14, Puntos Pits 1,450, Garantías 2 Activas).
3. Datos personales: app Nombre/Correo/Teléfono vs blueprint Nombre completo/Teléfono celular/Correo/Ciudad-Zona + "Editar" action.
4. Vehículos: app "Vehículos registrados" (3, with plates + chevrons) vs blueprint "Mis Vehículos" + "2 registrados" pill + status pills + "Agregar Tecnico" button.
5. Notificaciones: app single switch "Notificaciones activadas" vs blueprint "Preferencias de notificación" with 4 SwitchRows (mantenimiento/recordatorios/estado OT/promociones).
6. Missing Seguridad card ("Centro de Ayuda y Preguntas frecuentes", "Términos y Privacidad") and version footer "Pits360 v2.4 • Gestión Automotriz".
7. "Cerrar sesión" ✓ present (red outline vs blueprint red fill — minor).

## C3 Detalle vehículo (re-check) — PASS

Screenshot: `s3_c3.png` · **Fix verified: BottomNav visible, "Garaje" active ✓**

Issues:
1. **C2 card row not clickable**: tapping the vehicle card (name/body) does NOT navigate; only "Ver ficha" button opens C3. Recommend whole-row click.
2. "Actual" button vs blueprint "Actualizar".
3. Photo placeholder (car icon) vs blueprint photo.
4. Otherwise good: ACTIVO/DIESEL 2.8L chips, TabRow (Información/Historial OT 4/Alertas), KILOMETRAJE REGISTRADO + Último registro, MANTENIMIENTO PRÓXIMO, Ficha Técnica, Agendar + Descargar PDF.

## C4 Añadir vehículo (re-check) — PASS

Screenshot: `s3_c4.png` · **Fix verified: opens, no crash ✓** (entry point: C7a "+ Añadir vehículo" — Garaje itself has no add button) · BottomNav visible, Garaje active ✓

Form fields present vs blueprint: Placa/Matrícula *, Modelo *, Año de fabricación *, Tipo de combustible * (Gasolina/Diésel/Eléctrico/Híbrido + "Selección requerida"), Kilometraje actual *, photo upload, Guardar/Descartar ✓

Issues:
1. Missing blueprint sections: "Color del vehículo (Opcional)" (5 color radio buttons) and "Activar recordatorios automáticos de mantenimiento" switch.
2. "Año de fa..." — Año de fabricación field label truncated with ellipsis.
3. Did NOT save (per instructions).

## Incidental (C1, seen after confirm)

- Home "Agendar" button renders "**Aaendar**" (double-a typo) — `s3_c7c_confirm.png`.

## Systematic (all screens)

App uses its own demo dataset vs blueprint: user Juan Pérez (blueprint Carlos Méndez), vehicles Toyota Corolla/Honda Civic/Chevrolet Spark (blueprint Toyota Hilux/Volkswagen Amarok), prices/addresses/ratings differ. Consistent across C5-C10; flag as data-substitution decision, not per-screen bugs.

## Totals: 9 pass / 1 fail

## Prioritized issues

1. **C5** — card empty region (big icon-to-title gap) + chip/resultados copy deviations (item_taller layout, strings).
2. **C7c/C7b/C7a** — Total stays $0.00; never aggregates selected service price ($45.00) — price computation missing.
3. **C7a** — "+ + Añadir vehículo" double-plus (icon + text both render "+").
4. **C2** — vehicle card row not clickable; only "Ver ficha" navigates to C3.
5. **C4** — missing Color del vehículo + recordatorios switch sections; "Año de fa..." label truncated.
6. **C8** — missing header card, FAB "Nueva Cita", ayuda card; filter tabs differ from blueprint.
7. **C9** — missing notificación técnico / evidencia / desglose / ayuda sections.
8. **C6** — CTA note "Cancelación gratuita hasta 2h antes" missing; photo placeholder.
9. **C10** — missing stats, Seguridad card, version footer; title "Perfil" vs "Mi Perfil".
10. **C1** — "Aaendar" typo on Home Agendar button.
