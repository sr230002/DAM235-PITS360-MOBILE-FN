# Task F5.5 + F5.6 + F5.7 — Admin Screens Report

## Status: DONE

## Files Created

### Java
- `app/src/main/java/com/dramos/pits360/ui/admin/PagoSheetFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/admin/CatalogoFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/admin/ConfiguracionFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/admin/adapter/ServicioCatalogoAdapter.java`

### Layouts
- `app/src/main/res/layout/fragment_pago_sheet.xml`
- `app/src/main/res/layout/fragment_catalogo.xml`
- `app/src/main/res/layout/fragment_configuracion.xml`
- `app/src/main/res/layout/item_servicio_catalogo.xml`

### Modified
- `app/src/main/res/values/strings.xml` — added string resources for D5/D6/D7
- `app/src/main/res/navigation/nav_graph.xml` — added catalogoFragment + configuracionFragment
- `app/src/main/java/com/dramos/pits360/MainActivity.java` — wired d6_catalogo + d7_configuracion BottomNav items to navigation

## Implementation Details

### F5.5 PagoSheetFragment
- Extends `BottomSheetDialogFragment` with scrim behavior
- Displays total a pagar, monto input (numberDecimal), RadioGroup with Efectivo/Transferencia/Ventanilla
- Validation: monto > 0, método selected → Snackbar confirmation + dismiss
- Factory method `newInstance(double total)`

### F5.6 CatalogoFragment
- RecyclerView + `ServicioCatalogoAdapter` (nombre, descripción, precio, duración)
- Swipe-to-delete via `ItemTouchHelper` (LEFT|RIGHT)
- FAB "Agregar servicio", edit/eliminar buttons per item (Snackbar)
- Loads from `FakeServicioRepository` with progress indicator + empty state

### F5.7 ConfiguracionFragment
- Preferencias: TextInputLayout fields (nombre taller, dirección, teléfono)
- Equipo técnicos: static list (3 técnicos)
- Horarios: MaterialSwitch per day range (Lun-Vie, Sábado, Domingo)
- Guardar button with validation → Snackbar confirmation

## Verification

Build: `.\gradlew.bat assembleDebug --no-daemon -q` — **PASSED**

Note: `CatalogoFragment` uses deprecated `notifyDataSetChanged` / `ItemTouchHelper` APIs — acceptable for current codebase consistency.

## One-line Summary

Implemented PagoSheet (BottomSheetDialog), Catalogo (RecyclerView + swipe), Configuracion (form + switches) admin screens with nav + BottomNav wiring; build passes.
