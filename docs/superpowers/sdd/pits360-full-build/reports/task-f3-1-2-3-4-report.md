# Task F3.1–F3.4 — Cliente Screens Report

## Status: DONE

## Build

`.\gradlew.bat assembleDebug --no-daemon -q` → SUCCESS. APK: `app/build/outputs/apk/debug/app-debug.apk` (14.5 MB).

## Files created

### Java — `app/src/main/java/com/dramos/pits360/ui/cliente/`
- `HomeFragment.java` — C1. Hero preventivo, accesos rápidos, citas activas, garantía. Carga cita vía `HomeViewModel`.
- `GarajeFragment.java` — C2. Alerta preventiva, segmentos, RecyclerView de vehículos, auxilio vial, FAB.
- `DetalleVehiculoFragment.java` — C3. Ficha + historial mock. Recibe `vehiculoId` por arguments Bundle; back button → popBackStack.
- `AnadirVehiculoFragment.java` — C4. Formulario con validación (placa, modelo, año, km obligatorios). Guardar/Descartar → popBackStack.
- `viewmodel/HomeViewModel.java` — carga citas (FakeCitaRepository) + conteo vehículos.
- `viewmodel/GarajeViewModel.java` — carga vehículos (FakeVehiculoRepository).
- `adapter/VehiculoAdapter.java` — 2 variantes: posición 0 → alerta preventiva (Agendar/Ver ficha, progreso warning); resto → en norma (Historial/Gestionar, progreso success).

### Layouts — `app/src/main/res/layout/`
- `fragment_home.xml` — TopAppBar dehaze, sync pill, hero, 4 accesos, cita + garantía.
- `fragment_garaje.xml` — TopAppBar, alerta, segmentos+filtros, RecyclerView, auxilio, FAB.
- `fragment_detalle_vehiculo.xml` — TopAppBar back, foto con overlays (ACTIVO/DIESEL/km/cambiar foto), TabRow, km card, mantenimiento, ficha técnica, acciones.
- `fragment_anadir_vehiculo.xml` — TopAppBar back, cabecera, upload placeholder, campos (placa, modelo, año, km), combustible chips, switch recordatorios, dock Guardar/Descartar.
- `item_vehiculo.xml` — tarjeta vehículo para RecyclerView.

### Resources
- 24 drawables nuevos: `ic_dehaze`, `ic_add`, `ic_chevron_right`, `ic_warning`, `ic_speed`, `ic_shield`, `ic_sync`, `ic_edit`, `ic_photo_camera`, `ic_badge`, `ic_expand_more`, `ic_oil_barrel`, `ic_battery_charging_full`, `ic_electric_bolt`, `ic_cancel`, `ic_check`, `ic_verified`, `ic_local_gas_station`, `ic_content_copy`, `ic_download`, `ic_settings`, `ic_history`, `ic_support_agent`, `ic_tune`.
- `bg_chip_bordered.xml` — pill con borde action_subtle.
- `strings.xml` — ~90 strings nuevas (C1–C4 + common).

### Modificados
- `res/navigation/nav_graph.xml` — 4 fragments + acciones (`action_homeFragment_to_garajeFragment`, `action_garajeFragment_to_homeFragment`, `action_garajeFragment_to_detalleVehiculoFragment`, `action_garajeFragment_to_anadirVehiculoFragment`) + argumento `vehiculoId` (string) en detalle.
- `MainActivity.java` — BottomNav wired: visible solo en home/garaje, selección sincronizada con destino, items c1_home/c2_garaje navegan; c8/c5/c10 no-op (pantallas futuras).
- `ui/role/RoleFragment.java` — mock: navega a `homeFragment` al crear vista; oculta bottomNav propio.

## Notas

- Verificado: `assembleDebug` OK. No se ejecutaron tests instrumentales (sin emulator).
- F3.3 brief menciona `ServicioAdapter.java` pero la estructura de archivos del task no lo incluye → historial OT como contenido estático en layout (datos mock del blueprint).
- Mock data: repositorios Fake (F1.5) instanciados directamente en ViewModels (sin DI, consistente con arquitectura actual).
- Fotos vehículos: placeholder color `action_subtle` + icono `ic_directions_car` (nota del task), no los PNGs del blueprint Figma.
- BottomNav items c8/c5/c10 retornan true sin navegar (F4+).
