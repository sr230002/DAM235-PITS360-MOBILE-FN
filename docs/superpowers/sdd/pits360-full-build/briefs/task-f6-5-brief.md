# Task F6.5 — ZIP + PDF Integrantes

## Qué es esto

Fase final Pits360. Release build + ZIP + PDF integrantes.

## Requisitos exactos

### Release build

```powershell
.\gradlew.bat assembleRelease
```

### ZIP

Crear `Pits360.zip` en raíz con:
- Proyecto completo (app/, gradle/, build.gradle.kts, settings.gradle.kts, gradlew, gradlew.bat, local.properties excluido)
- `INTEGRANTES.pdf` con: Carnet, Apellidos, Nombres, Nombre del proyecto, Descripción

### PDF Integrantes

Template `INTEGRANTES.pdf` con campos:
- INSTITUCION: Universidad de El Salvador (UES)
- CARRERA: Ingeniería en Desarrollo de Software
- ASIGNATURA: Desarrollo de Aplicaciones Móviles II (DAM-235)
- TIPO_EVALUACION: Grupal
- TEMA_PROYECTO: Programación de una App móvil empresarial
- MAXIMO_INTEGRANTES: 2
- INTEGRANTES:
  1. Carnet: [pendiente], Apellidos: [pendiente], Nombres: [pendiente]
  2. Carnet: [pendiente], Apellidos: [pendiente], Nombres: [pendiente]

## Restricciones

- No editar `DAM235-PITS360`
- Excluir local.properties del ZIP
- Release sin minificación (isMinifyEnabled = false)

## Reporte

`docs/superpowers/sdd/pits360-full-build/reports/task-f6-5-report.md`
