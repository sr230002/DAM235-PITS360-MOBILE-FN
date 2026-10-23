# Task F3.2 — C2 Garaje

## Blueprint

`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\02-cliente\c2-garaje.html`

## Estructura

- TopAppBar: dehaze + "Garaje" + notifications_unread
- Alerta preventiva: "Próximo servicio: en 12 días"
- Segmentos: "Activos (2)" / "Historial" + Filtros
- 2 vehículo cards: Toyota Hilux + Volkswagen Amarok
  - Foto, odómetro, combustible chip
  - Servicio sugerido + progreso
  - Acciones: Agendar/Ver ficha o Historial/Gestionar
- Auxilio vial card
- FAB "Añadir Vehiculo"
- BottomNav: 5 tabs (Garaje activo)

## Archivos

- `ui/cliente/GarajeFragment.java`
- `layout/fragment_garaje.xml`
- `adapter/VehiculoAdapter.java`
- `viewmodel/GarajeViewModel.java`

## Restricciones

- No editar `DAM235-PITS360`
- RecyclerView para lista vehículos
- Copy verbatim

## Reporte

`docs/superpowers/sdd/pits360-full-build/reports/task-f3-2-report.md`
