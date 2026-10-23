# Task F3.5–F3.9 Report — Cliente Screens

## Status: DONE

## Summary
Implemented 5 Cliente screens (Directorio, Detalle Taller, Reserva Steps 1–3) with full navigation, adapters, viewmodel, and BottomNav wiring.

## Files Created

### Java (5 fragments + 1 adapter + 1 viewmodel)
- `app/src/main/java/com/dramos/pits360/ui/cliente/DirectorioFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/DetalleTallerFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/ReservaPaso1Fragment.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/ReservaPaso2Fragment.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/ReservaPaso3Fragment.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/adapter/TallerAdapter.java`
- `app/src/main/java/com/dramos/pits360/ui/cliente/viewmodel/ReservaViewModel.java`

### Layouts (8 files)
- `app/src/main/res/layout/fragment_directorio.xml`
- `app/src/main/res/layout/fragment_detalle_taller.xml`
- `app/src/main/res/layout/fragment_reserva_paso1.xml`
- `app/src/main/res/layout/fragment_reserva_paso2.xml`
- `app/src/main/res/layout/fragment_reserva_paso3.xml`
- `app/src/main/res/layout/item_taller.xml`
- `app/src/main/res/layout/item_servicio.xml`
- `app/src/main/res/layout/item_select_card.xml`
- `app/src/main/res/layout/item_celda_calendario.xml`

### Modified
- `app/src/main/res/navigation/nav_graph.xml` — added 5 fragments + actions
- `app/src/main/java/com/dramos/pits360/MainActivity.java` — BottomNav wiring for new screens
- `app/src/main/res/values/strings.xml` — added all new string resources

## Architecture Decisions
- **ReservaViewModel**: Shared state across 3-step reservation flow (vehículo, servicios, fecha, hora, total)
- **TallerAdapter**: RecyclerView adapter with Agendar + Brújula action callbacks
- **Calendar**: GridLayoutManager(7) with custom CalendarAdapter for month view
- **TimeSlots**: ChipGroup with single-selection behavior
- **Stepper**: Custom LinearLayout with 3 segments (colored circles + labels)
- **Navigation**: All fragments wired via nav_graph.xml actions

## Build Verification
`.\gradlew.bat assembleDebug --no-daemon -q` — **PASSED** (no output = success)

## Notes
- Mock data from FakeTallerRepository, FakeServicioRepository, FakeVehiculoRepository
- ReservaViewModel state is per-fragment (not persisted across process death)
- Calendar uses current month; day selection updates ViewModel
- BottomNav shows on all Cliente screens (Home, Garaje, Directorio, Detalle, Reserva 1–3)
- Map buttons are stubs (no external map intent in this phase)
