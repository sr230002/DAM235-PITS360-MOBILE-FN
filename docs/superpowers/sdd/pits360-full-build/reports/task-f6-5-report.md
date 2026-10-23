# Task F6.5 — Release build + ZIP + PDF Integrantes — Report

**Status:** DONE
**Date:** 2026-09-27

## What was done

### 1. Release build
- Ran `.\gradlew.bat assembleRelease --no-daemon -q` — **BUILD SUCCESSFUL**
- Output: `app/build/outputs/apk/release/app-release-unsigned.apk` (12.7 MB)
- No minification (`isMinifyEnabled = false`), per constraints
- Only warning: deprecated API usage in `CatalogoFragment.java` (non-blocking)

### 2. Pits360.zip
- Created at project root: `Pits360.zip` (6.2 MB)
- Contents: `app/`, `gradle/`, `docs/`, `gradle.properties`, `gradlew`, `gradlew.bat`, `build.gradle.kts`, `settings.gradle.kts`, `.gitignore`, `AGENTS.md`, `INTEGRANTES.pdf`
- **Excluded** (verified via `tar -tf`): `local.properties`, `.gradle/`, `build/`, `.idea/`

### 3. INTEGRANTES.pdf
- Created at project root: `INTEGRANTES.pdf` (50 KB)
- Generated via headless Edge print-to-PDF from HTML template
- Fields per brief:
  - INSTITUCION: Universidad de El Salvador (UES)
  - CARRERA: Ingeniería en Desarrollo de Software
  - ASIGNATURA: Desarrollo de Aplicaciones Móviles II (DAM-235)
  - TIPO_EVALUACION: Grupal
  - TEMA_PROYECTO: Programación de una App móvil empresarial
  - MAXIMO_INTEGRANTES: 2
  - Nombre del proyecto: Pits360
  - Descripción: gestión de órdenes de servicio en talleres automotrices
  - INTEGRANTES table: 2 rows with Carnet/Apellidos/Nombres = [pendiente]

## Files created
- `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO\Pits360.zip`
- `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO\INTEGRANTES.pdf`
- `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO\app\build\outputs\apk\release\app-release-unsigned.apk` (build output)

## Notes
- `DAM235-PITS360` sibling project untouched (read-only respected)
- Integrante names left as [pendiente] — user must fill in actual carnets/nombres
- APK is unsigned (no signing config in project) — expected for this project setup
