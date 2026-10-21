# Task F6.1 — Room DAO

## Qué es esto

Fase final Pits360. Implementar Room entities + DAOs reales.

## Requisitos exactos

### Entities en `data/entity/`
- `VehiculoEntity` — id, placa, marca, modelo, anio, kilometraje
- `OrdenEntity` — id, numero, estado, vehiculoId, tallerId, fecha, total
- `CitaEntity` — id, fecha, hora, estado, vehiculoId, tallerId
- `TallerEntity` — id, nombre, direccion, telefono, rating
- `ServicioEntity` — id, nombre, descripcion, precio, duracion

### DAOs en `data/dao/`
Implementar Room `@Dao` con operaciones CRUD básicas.

### Database en `data/db/`
`AppDatabase` con `@Database` annotation, 5 entities.

## Restricciones

- No editar `DAM235-PITS360`
- Dependencias Room en build.gradle.kts
- KSP para Room compiler

## Reporte

`docs/superpowers/sdd/pits360-full-build/reports/task-f6-1-report.md`
