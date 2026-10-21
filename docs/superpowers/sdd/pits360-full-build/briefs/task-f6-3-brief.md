# Task F6.3 — Sync WorkManager

## Qué es esto

Fase final Pits360. Implementar sincronización bidireccional con WorkManager.

## Requisitos exactos

### SyncWorker en `data/sync/`
- `SyncWorker` — corrida periódica (WorkManager)
- Sincroniza: vehículos, órdenes, citas, talleres, servicios
- Queue offline: guardar cambios localmente, sync cuando haya red

### SyncRepository en `data/sync/`
- `SyncRepository` — coordina sync bidireccional
- `SyncStatus` — LiveData con estado (SYNCING, SYNCED, ERROR, OFFLINE)

## Restricciones

- No editar `DAM235-PITS360`
- WorkManager dependency
- Online/offline detection

## Reporte

`docs/superpowers/sdd/pits360-full-build/reports/task-f6-3-report.md`
