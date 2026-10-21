# Plan: Bugs de UX en dispositivo (Pits360 app)

- Fecha: 17-10-2026 · Tamaño: M-L · Stack: Android Java, XML Views, Material 3
- Estado global: ✅ **Completado** (8/8) · Agentes usados: 7/10 (2 explore + 4 coder + verificación en orquestador)

## Bugs reportados por el usuario (17-10)

1. **Login: error no muestra mensaje** — solo "400"/"401"; el backend retorna `envelope.message` bien pero la app no lo pinta.
2. **Sin scroll con teclado activo** — al completar campos el teclado tapa el form y no se puede seguir bajando.
3. **Inputs no semánticos** — email debe abrir teclado con `@`, número con numérico, etc. (`inputType` + `autofillHints`).
4. **Foto de vehículo no se guarda** — queda la imagen por default tras agregar.
5. **Selector de color de vehículo sin interacción** — no se puede cambiar el color.
6. **Safe area / edge-to-edge roto** — header no visible (bajo status bar), status bar "a tientas", bottom nav cortado.
7. **Sin opción dark/light** — no hay switch (existe `values-night`).

8. **Splash +3 s de duración** — pedido 17-10 (nuevo).

## Supuestos y decisiones
- El toggle dark/light irá en el **drawer** de MainActivity (visible en los 3 roles) y se persistirá en SharedPreferences + `AppCompatDelegate`. (Decisión autónoma; mover si el usuario prefiere.)
- Safe area: fix con WindowInsetsCompat sobre una vista que honre padding (`CoordinatorLayout`, NO el `DrawerLayout` — lo ignora).
- Color del vehículo: el backend no tiene campo; se persiste **local** (SharedPreferences por id).

## Diagnósticos (explore, 17-10)

- **B1 login error:** `AuthRepositoryImpl.java:46/82/108` — en no-2xx Retrofit deja el body en `errorBody()` (`response.body()` es null) y el código nunca lo parsea → fallback `"Error de autenticacion: " + code`. El fragment ya pinta `message` bien. Fix: parsear `errorBody` con Gson → `ApiResponse.message`.
- **B2 inputs:** `inputType` ya correcto; **0 `autofillHints`** en toda la app. Falta en 7 EditText (login: `username`/`password`; registro: `name`/`emailAddress`/`phone`/`newPassword`).
- **B3 teclado/scroll:** form ya en ScrollView + `adjustResize`; el bug es el mismo inset no-op del B6 (edge-to-edge forzado en SDK 36). Fix: insets de IME en el host.
- **B4 foto:** la subida funciona; **nadie lee el adjunto de vuelta** — `getAdjuntosVehiculo` sin callers; `item_vehiculo.xml:87` y `fragment_detalle_vehiculo.xml:42` con `src` default fijo; `VehiculoAdapter` ni busca `iv_foto`. Fix: cargar `GET adjuntos/vehiculo/{id}` en adapter+detalle (BitmapFactory, sin libs nuevas).
- **B5 color:** `fragment_anadir_vehiculo.xml:450-499` — 5 círculos SIN ids ni listener; nada persistido. Fix: ids + listener (patrón `seleccionarCombustible:244-259`) + SharedPreferences.
- **B6 safe area:** `MainActivity.java:44-52` aplica insets como padding al `DrawerLayout`, que **ignora su propio padding** (evidencia: fuente `drawerlayout:1.1.1`). Topbar bajo status bar, bottom nav cortado. Fix: aplicar a `CoordinatorLayout` (con id) o `nav_host`+`bottom_nav`.
- **B7 dark:** `values-night` completo pero solo sigue al sistema; `is_light_mode` sin consumidores; sin UI ni `AppCompatDelegate`.

## Tareas (recon → ejecución)

### Fase 0 — Reconocimiento ✅
- [x] 0.1 Login error + inputs semánticos (auth) — `explore` sesión `ses_eb59625eaffezP7qcrcKHsT8sI` · ✔ causa raíz por bug
- [x] 0.2 Form vehículo (teclado/scroll, foto, color) + insets/theme/dark — `explore` sesión `ses_eb59625e8ffecnnbQK64Mad2ma` · ✔ 5 causas raíz

### Fase 1 — Ejecución (coders por archivos disjuntos)
- [x] 1.1 Login error `errorBody` + autofillHints + splash +3 s — `mobile-coder` sesión `ses_eb58d2880ffeHVJ5yOpfSu3fos` · ✔ `parseErrorBody` en login/register/me + hints en 7 inputs + splash 2000→5000ms · evidencia: 401 real muestra "Credenciales inválidas" · build verde
- [x] 1.3 Selector de color con ids + listener + persistencia — `mobile-coder` sesión `ses_eb58d287dffeFQH5U1WRAjLkMA` · ✔ 5 `FrameLayout` `color_opcion_1..5` + check + `vehiculo_color_<id>` en prefs (evidencia real `=oscuro`) · build/test verdes
- [x] 1.4 Safe area insets (topbar/bottom nav/IME) + 1.5 Dark toggle drawer — `mobile-coder` sesión `ses_eb58d2863ffeN4rIdUFpKcC0Il` · ✔ insets en `content_root` (top+navbar) + IME en `nav_host` + padding `bottom_nav`; `nav_tema` en 3 drawers con `theme_mode` persistido (evidencia `=dark`) · bools sin uso eliminados · build verde + capturas
- [x] 1.7 Foto real en Garaje + DetalleVehiculo — `mobile-coder` sesión `ses_eb58d285fffeqmiNMPYmejBAJ1` · ✔ `VehiculoAdapter.cargarFoto` + cache + descarga (HttpURLConnection) + tag anti-reciclaje; `DetalleVehiculoFragment` idem · evidencia: logcat `bitmap set for cccccccc-...` + captura `foto-real.png` · sin libs nuevas

### Fase 2 — Verificación
- [x] 2.1 Smoke por bug en emulador (`Pixel_10_Pro_XL`) — ✔ verificado por el orquestador con MCP: error login → `tv_error="Credenciales inválidas"` · splash `5000ms` (código) · safe area: `top_app_bar y=318` + `bottom_nav` termina en 2920 (antes cortado) · foto real en card · color: check se mueve al tap + persistido · scroll con IME abierto ✅ · drawer "Tema claro" → app cambia a light en vivo · dark persistido al reabrir
- [x] 2.2 Regresión: login OK, garaje OK, reserva OK — ✔ login real OK · Garaje multi-vehículo con scroll · sin crashes (`logcat -b crash` limpio)

## Verificación final
- [x] `assembleDebug` + `test` verdes (final consolidado 24s) · [x] smoke de los 7 bugs + splash en emulador · [x] sin crashes

## Registro (log)
- 17-10 · Plan creado; 2 explores lanzados.
- 17-10 · Diagnósticos: causa raíz por bug (errorBody no parseado, 0 autofillHints, insets no-op en DrawerLayout, adjuntos sin lectura, color sin ids, sin AppCompatDelegate).
- 17-10 · 4 coders en paralelo (color · login+autofill+splash · safe area+dark · foto). 3 con evidencia de prefs/logcat; el de foto con captura + logcat `bitmap set`.
- 17-10 · Verificación del orquestador en emulador (MCP mobile-next): 8/8 bugs ✅ + regresión OK + build final verde.
- Pendiente menor: probar en móvil físico con teclado físico real (el emulador validó el scroll con IME).
