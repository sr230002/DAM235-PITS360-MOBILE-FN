# Task F0.3 — Dimens

## Qué es esto

Ola 0 de Pits360. Crear `dimens.xml` con medidas fijas del blueprint.

## Requisitos exactos

### `app/src/main/res/values/dimens.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Medidas de pantalla (referencia, no layouts) -->
    <dimen name="pits360_design_width">390dp</dimen>
    <dimen name="pits360_design_width_wide">412dp</dimen>

    <!-- Cromo superior e inferior -->
    <dimen name="pits360_top_app_bar_height">48dp</dimen>
    <dimen name="pits360_bottom_nav_height">60dp</dimen>
    <dimen name="pits360_bottom_nav_cell_height">58dp</dimen>

    <!-- Slot de glifo -->
    <dimen name="pits360_icon_12">12dp</dimen>
    <dimen name="pits360_icon_14">14dp</dimen>
    <dimen name="pits360_icon_15">15dp</dimen>
    <dimen name="pits360_icon_16">16dp</dimen>
    <dimen name="pits360_icon_18">18dp</dimen>
    <dimen name="pits360_icon_20">20dp</dimen>
    <dimen name="pits360_icon_22">22dp</dimen>
    <dimen name="pits360_icon_24">24dp</dimen>

    <!-- Textos -->
    <dimen name="pits360_text_display">36sp</dimen>
    <dimen name="pits360_text_title">16sp</dimen>
    <dimen name="pits360_text_titlesmall">14sp</dimen>
    <dimen name="pits360_text_body">14sp</dimen>
    <dimen name="pits360_text_label">12sp</dimen>
    <dimen name="pits360_text_caption">10sp</dimen>
</resources>
```

## Restricciones

- NO crear escala de espaciado (no `spacing_xs`, etc.)
- NO crear `pits360_status_bar_height` (usa WindowInsets)
- NO crear `pits360_screen_height` (contenido scrolleable)

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-3-report.md`.
