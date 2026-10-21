# Screen Review 1 — A1..A4, C1..C4

Date: 2026-10-03 · Emulator: emulator-5554 (1344x2992, density 3x) · App: com.dramos.pits360 (fresh install)
Method: adb screencap + uiautomator dump; blueprints read-only from DAM235-PITS360\pits360-v2-space\figma\html\screens\

Note: 01-auth contains only 3 blueprints (splash.html, a1-login.html, a2-registro.html) — there is NO a3/a4 role blueprint. A4 reviewed against code only.

---

## A1 Splash — PASS
- screenshot: C:\Users\david\AppData\Local\Temp\sp4.png (burst-captured; splash auto-advances at 2 s)
- Blueprint: 01-auth\splash.html (Light, 390x844)
- Present: orange logo square + white glyph, "Pits360" brand, "Gestión Integral Automotriz" tagline, progress bar, "Sincronizando operaciones..." text, "PITS360 ENTERPRISE v3.4" badge chip.
- issues:
  - logoHallo ring + 4 dots + logo badge missing (blueprint: 145px ring, 4 accent dots, 19px badge) — app shows bare 64dp orange square.
  - Brand two-tone missing: blueprint "Pits" dark + "360" orange 36px/800; app renders "Pits360" in one dark color.
  - Lemma side lines (16px rules) missing.
  - Progress is indeterminate spinner; blueprint shows determinate 192x4 track half-filled (96x2).
  - Green status dot before "Sincronizando operaciones..." missing.
  - Enterprise badge check icon (✓) missing.
  - Bottom indicator bar (128x4) missing.
  - Cold-start flash of default AOSP robot launcher icon (Android 12+ system splash) before app splash — app launcher icon is the unbranded AS template (green grid + robot), see ic_launcher_background.xml / ic_launcher_foreground.xml.

## A2 Login — FAIL
- screenshot: C:\Users\david\AppData\Local\Temp\s1b.png
- Blueprint: 01-auth\a1-login.html (Light, 390x844)
- Present: logo, "Iniciar Sesion", Correo field (mail icon), Contranseña field (lock icon + eye toggle), "¿Olvidaste tu contraseña?", "Ingresar" button (check icon), "¿No tienes cuenta? Regístrate", "Modo offline disponible" pill.
- issues:
  - MISSING Branding block: blueprint shows "Pits360" wordmark (36px/800, "360" in orange) + "GESTIÓN INTEGRAL AUTOMOTRIZ" lemma under the logo — fragment_login.xml has neither TextView (confirmed in layout).
  - Fields use hint-inside Material TextInputLayout; blueprint shows label above box + pre-filled value ("usuario@ues.edu.sv" / "************").
  - "Ingresar" icon at text-start (left); blueprint Button/PrimaryIcon has icon at right.
  - Password eye-toggle icon not in blueprint.
  - Footer indicator (128x4) missing.
  - Logo badge missing (consistent with A1).

## A3 Registro — PASS
- screenshot: C:\Users\david\AppData\Local\Temp\s3.png
- Blueprint: 01-auth\a2-registro.html (Dark, 412x925 — the only Dark screen)
- Present: logo + "Pits360" + lemma, "Crear cuenta" + subtitle, 5 fields (Nombre completo/person, Correo electrónico/mail, Teléfono celular/phone, Contraseña/lock, Confirmar contraseña/lock), terms checkbox + text, "Registrarme" button (check icon), "¿Ya tienes cuenta? Inicia sesión", feature card "Diseñado para Operaciones de Taller" + body.
- issues:
  - MISSING TopAppBar with back arrow (blueprint: TopAppBar instOf Detalle=Atras, arrow_back_ios_new) — no back navigation on this screen.
  - Dark mode not implemented: blueprint A2 is real Dark design; app renders Light.
  - Checkbox unchecked; blueprint shows checked (orange ✓).
  - Logo badge missing.
  - Field style: hint-inside boxes vs blueprint label-above + value.
  - Feature card icon (precision_manufacturing) below fold at default scroll.

## A4 Role/selector — PASS (no blueprint; code review only)
- screenshot: n/a — no user-facing screen
- Blueprint: none exists in 01-auth (only splash/a1/a2).
- Code: RoleFragment.java = empty NavHostFragment + hidden BottomNav; onViewCreated immediately auto-navigates by email content ("tecnico"→tecnicoOrdenes, "admin"→dashboardAdmin, else→homeFragment). Transient pass-through, bottomNav GONE.
- issues: none (no UI to compare). Note: routing is implicit by email substring, not a user-selected role.

## C1 Home — PASS
- screenshot: C:\Users\david\AppData\Local\Temp\s5.png (+ C:\Users\david\AppData\Local\Temp\s5b.png scrolled)
- Blueprint: 02-cliente\c1-home.html (Light, 390x1103)
- Present: TopAppBar (dehaze + "Bienvenido"), sync line ("Modo online sincronizado" + "Act: Hoy, 08:45 AM"), Hero (Atención preventiva chip, Toyota Hilux 2022, oil-change title, odometer 72,450 km, progress track, Taller sugerido + Agendar), Accesos Rápidos (4 cells: Reservar cita, Mis órdenes, Mi garaje, Buscar taller — all icons+subs), Mis citas activas (1) + Ver todas, Appointment card (Taller Central Pits360, Confirmada, Servicio, Fecha, ABC-123 plate, Detalles), Garantía PitsCare 360 strip + chevron, BottomNav 5 tabs (Inicio active).
- issues:
  - TopAppBar trail icon (notifications_unread bell) missing — right side empty.
  - Hero decorative build icon (top-right of hero) missing.
  - Appointment icon glyph differs (wrench vs blueprint build) — minor.

## C2 Garaje — FAIL
- screenshot: C:\Users\david\AppData\Local\Temp\s6.png (+ C:\Users\david\AppData\Local\Temp\s6c.png scrolled)
- Blueprint: 02-cliente\c2-garaje.html (Light, 390x1265)
- Present: TopAppBar "Garaje", ALERTA PREVENTIVA card, Activos (2)/Historial segments + Filtros, 2 vehicle cards (nombre+año, placa, foto area, km chip, DIESEL chip, servicio/progreso, Agendar/Ver ficha · Historial/Gestionar), Auxilio Vial strip + Llamar, FAB "+ Añadir Vehiculo", BottomNav Garaje active.
- issues:
  - PLACEHOLDER vehicle photos: app shows beige box with faint car silhouette; blueprint ships real photo (assets/img/photo-garage-hilux-1.png). Photo drawable missing.
  - Vehicle data mismatch: app vehicles "Toyota Corolla 2020" (ABC-123, 45,000 km) + "Honda Civic 2019" (XYZ-789, 62,000 km); blueprint "Toyota Hilux 2022" (ABC-123, 72,450 km) + "Volkswagen Amarok 2021" (ABC-123). Both app vehicles share the copied desc "2.8 TDI Double Cab 4x4 MT".
  - Card-2 "Historial" button is orange/primary; blueprint Button/SecondaryIcon (white).
  - Auxilio icon glyph: headphones vs blueprint support_agent.
  - notifications_unread bell missing in top bar (same as C1).
  - Card row itself is not tappable; detail opens only via "Ver ficha" button (blueprint implies card→detail).

## C3 Detalle vehículo — FAIL
- screenshot: C:\Users\david\AppData\Local\Temp\s9.png (+ C:\Users\david\AppData\Local\Temp\s9b.png scrolled)
- Blueprint: 02-cliente\c3-detalle-vehiculo.html (Light, 390x1143)
- Present: TopAppBar (back arrow + "Garaje"), photo card (ACTIVO badge, Cambiar foto, 72,450 km chip), TabRow (Información active / Historial OT 4 / Alertas dot), KILOMETRAJE REGISTRADO 72,450 km + Actualizar button, Último registro, MANTENIMIENTO PRÓXIMO card (en ~500 km), Ficha Técnica (Verificada por Pits360, Marca&Modelo Toyota/HILUX, Año 2022, Transmisión, Motor, VIN cell + copy icon), Agendar + Descargar ficha técnica PDF buttons.
- issues:
  - MISSING BottomNav: blueprint C3 shows BottomNav (Garaje active); detail screen has none (content runs to screen bottom).
  - VIN cell value shows plate "ABC-123" instead of blueprint VIN "8AJHA8CD3N019****" (mock data bug).
  - Edit button text "Actual"; blueprint "Actualizar".
  - DIESEL 2.8L chip on photo renders as empty white pill (top-right) — text not visible.
  - Photo placeholder (same missing drawable as C2).
  - Data follows selected vehicle (45,000 km / 2020) — consistent with C2 mismatch.
  - Mantenimiento icon glyph: wrench vs blueprint build_circle — minor.
  - notifications_unread bell missing in top bar.

## C4 Añadir vehículo — FAIL (CRASH, BLOCKED)
- screenshot: none — app crashes on open (C:\Users\david\AppData\Local\Temp\s10b.png shows launcher after crash)
- Blueprint: 02-cliente\c4-anadir-vehiculo.html (Light, 390x1250)
- Repro: Garaje → tap FAB "+ Añadir Vehiculo" → app dies.
- Stacktrace (logcat):
  ```
  FATAL EXCEPTION: main
  android.view.InflateException: Binary XML file line #180 in com.dramos.pits360:layout/fragment_anadir_vehiculo:
  EditText needs to be an AutoCompleteTextView if an Exposed Dropdown Menu is being used.
  Caused by: java.lang.RuntimeException: EditText needs to be an AutoCompleteTextView if an Exposed Dropdown Menu is being used.
      at com.dramos.pits360.databinding.FragmentAnadirVehiculoBinding.inflate(FragmentAnadirVehiculoBinding.java:122)
      at com.dramos.pits360.ui.cliente.AnadirVehiculoFragment.onCreateView(AnadirVehiculoFragment.java:21)
  ```
- Root cause: fragment_anadir_vehiculo.xml — TextInputLayouts til_modelo (line 165) and til_anio (line 184) use app:endIconMode="dropdown_menu" with plain TextInputEditText instead of AutoCompleteTextView.
- issues: screen unreachable — full comparison blocked.

---

totals: 4 pass / 4 fail

## Prioritized issues
1. C4 Añadir vehículo — app CRASH on open (InflateException, fragment_anadir_vehiculo.xml line ~180: dropdown_menu needs AutoCompleteTextView). Blocks entire screen. File: app/src/main/res/layout/fragment_anadir_vehiculo.xml
2. C2 Garaje — vehicle photos are placeholders (blueprint photo asset missing). File: app/src/main/res/layout/item_vehiculo.xml / missing drawable
3. C2 Garaje — vehicle mock data wrong (Corolla 2020 / Honda Civic 2019 vs blueprint Hilux 2022 / Amarok 2021; copied desc, km 45,000/62,000 vs 72,450). File: app/src/main/java/com/dramos/pits360/ui/cliente/viewmodel/GarajeViewModel.java (mock data)
4. C3 Detalle — BottomNav missing (blueprint has Garaje-active nav). File: app/src/main/res/layout/fragment_detalle_vehiculo.xml
5. C3 Detalle — VIN cell shows plate "ABC-123" instead of VIN. File: mock data in DetalleVehiculoFragment/ViewModel
6. A2 Login — "Pits360" wordmark + "GESTIÓN INTEGRAL AUTOMOTRIZ" lemma missing (Branding block incomplete). File: app/src/main/res/layout/fragment_login.xml
7. C3 Detalle — "Actual" should be "Actualizar"; DIESEL 2.8L chip text invisible. File: fragment_detalle_vehiculo.xml / strings
8. A3 Registro — TopAppBar back arrow missing; Dark mode not implemented (blueprint is the only Dark screen). File: fragment_registro.xml / themes.xml
9. C1/C2/C3 — notifications_unread bell missing in TopAppBar trail. File: fragment_home.xml / fragment_garaje.xml / fragment_detalle_vehiculo.xml
10. A1 Splash — logoHallo ring/dots/badge, two-tone "360", lemma side lines, determinate progress, green dot, badge ✓, bottom indicator all missing; default AOSP robot launcher icon flashes at cold start. File: fragment_splash.xml, drawable/ic_launcher_*
11. C2 Garaje — card-2 "Historial" button primary instead of secondary; card row not tappable (detail only via "Ver ficha"). File: VehiculoAdapter.java / item_vehiculo.xml
