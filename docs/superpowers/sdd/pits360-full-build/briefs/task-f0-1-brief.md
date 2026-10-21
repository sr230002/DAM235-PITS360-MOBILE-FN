# Task F0.1 — Tokens de color

## Qué es esto

Ola 0 de Pits360. Crear sistema de tokens de color para app Android Java/XML. Sin dependencias externas. Solo `res/values/colors.xml` y `res/values-night/colors.xml`.

## Requisitos exactos

### `app/src/main/res/values/colors.xml` — 60 tokens modo claro

Crear XML con los 60 tokens semánticos de `tokens.json` (fuente: `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\assets\tokens.json`).

**Regla de nombre**: Figma `color/bg/app` → Android `@color/bg_app`
- `/` → `_`
- `-` → `_`
- Prefijo `color/` → ``

Ejemplos:
- `color/bg/app` → `bg_app`
- `color/status/info-bg` → `status_info_bg`
- `color/text/on-action` → `text_on_action`
- `color/action/primary` → `action_primary`

### `app/src/main/res/values-night/colors.xml` — 22 tokens modo oscuro

Solo los 22 tokens que cambian de modo (los otros 38 se heredan automáticamente).

Tokens que SÍ cambian (del blueprint):
- `bg_app`, `bg_surface`, `text_primary`, `text_muted`, `border_default`, `border_input`, `action_subtle`, `status_info_bg`, `status_success_bg`, `status_warning_bg`, `status_danger`, `status_danger_bg`, `text_label`, `text_placeholder`, `text_action_subtle`, `text_muted_strong`, `text_strong`, `bg_subtle`, `text_secondary`, `text_nav_muted`, `border_divider`, `icon_default`

### Formato XML

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="bg_app">#FFFFFF</color>
    ...
</resources>
```

## Fuente de verdad

`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\assets\tokens.json`

Los valores hex EXACTOS están en ese archivo. No inventar colores. No redondear.

## Restricciones

- Package: `com.dramos.pits360`
- No usar dependencias externas
- No crear archivos fuera de `app/src/main/res/values/` y `app/src/main/res/values-night/`
- No editar `DAM235-PITS360` (solo lectura)

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-1-report.md` con:
- Lista de tokens creados (60 light + 22 night)
- Verificación contra tokens.json
- Cualquier discrepancia encontrada
