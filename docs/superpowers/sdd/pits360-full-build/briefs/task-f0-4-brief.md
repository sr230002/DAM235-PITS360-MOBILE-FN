# Task F0.4 — Fuentes Inter

## Qué es esto

Ola 0 de Pits360. Crear recursos de fuente Inter (5 pesos) para `res/font/`.

## Requisitos exactos

### `app/src/main/res/font/inter.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<font-family xmlns:android="http://schemas.android.com/apk/res/android">
    <font android:font="@font/inter_regular" android:fontStyle="normal" android:fontWeight="400" />
    <font android:font="@font/inter_medium" android:fontStyle="normal" android:fontWeight="500" />
    <font android:font="@font/inter_semibold" android:fontStyle="normal" android:fontWeight="600" />
    <font android:font="@font/inter_bold" android:fontStyle="normal" android:fontWeight="700" />
    <font android:font="@font/inter_extrabold" android:fontStyle="normal" android:fontWeight="800" />
</font-family>
```

### Archivos de fuente

Crear 5 archivos `.ttf` en `app/src/main/res/font/`:
- `inter_regular.ttf` (400)
- `inter_medium.ttf` (500)
- `inter_semibold.ttf` (600)
- `inter_bold.ttf` (700)
- `inter_extrabold.ttf` (800)

## Obtención de fuentes

Descargar de https://github.com/rsms/inter/releases o usar variable font. Si no se puede descargar, crear placeholder con `android:fontFamily="sans-serif"` y weights correspondientes.

## Restricciones

- No editar `DAM235-PITS360`
- No crear layouts

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-4-report.md`.
