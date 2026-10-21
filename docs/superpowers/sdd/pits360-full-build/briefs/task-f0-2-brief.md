# Task F0.2 — tema Material 3 + TextAppearance

## Qué es esto

Ola 0 de Pits360. Crear tema base Material 3 y 6 estilos de texto `TextAppearance.Pits360.*`.

## Requisitos exactos

### `app/src/main/res/values/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Pits360" parent="Theme.Material3.DayNight.NoActionBar">
        <item name="android:windowBackground">@color/bg_app</item>
        <item name="colorPrimary">@color/action_primary</item>
        <item name="colorOnPrimary">@color/text_on_action</item>
        <item name="colorError">@color/status_danger</item>
        <item name="colorSurface">@color/bg_surface</item>
        <item name="colorOnSurface">@color/text_primary</item>
        <item name="android:statusBarColor">@android:color/transparent</item>
        <item name="android:navigationBarColor">@android:color/transparent</item>
    </style>

    <!-- 6 TextAppearance -->
    <style name="TextAppearance.Pits360.Display" parent="TextAppearance.Material3.Body1">
        <item name="android:fontFamily">@font/inter</item>
        <item name="android:textSize">36sp</item>
        <item name="android:textColor">@color/text_primary</item>
        <item name="android:textStyle">bold</item>
        <item name="android:textFontWeight">800</item>
    </style>
    <!-- ... Title 16sp/700, TitleSmall 14sp/700, Body 14sp/400, Label 12sp/700, Caption 10sp/500 -->
</resources>
```

### `app/src/main/res/values-night/themes.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Pits360" parent="Theme.Material3.DayNight.NoActionBar">
        <!-- Mismos colores, hereda de values-night/colors.xml -->
    </style>
</resources>
```

### `app/src/main/res/values/bools.xml`

```xml
<resources>
    <bool name="is_light_mode">true</bool>
</resources>
```

### `app/src/main/res/values-night/bools.xml`

```xml
<resources>
    <bool name="is_light_mode">false</bool>
</resources>
```

## TextAppearance exactos

| Name | Size | Weight | Font |
|---|---|---|---|
| `TextAppearance.Pits360.Display` | 36sp | 800 | inter |
| `TextAppearance.Pits360.Title` | 16sp | 700 | inter |
| `TextAppearance.Pits360.TitleSmall` | 14sp | 700 | inter |
| `TextAppearance.Pits360.Body` | 14sp | 400 | inter |
| `TextAppearance.Pits360.Label` | 12sp | 700 | inter |
| `TextAppearance.Pits360.Caption` | 10sp | 500 | inter |

## Restricciones

- Usar `Theme.Material3.DayNight.NoActionBar` como parent
- Edge-to-edge: `statusBarColor` y `navigationBarColor` transparent
- `windowBackground` = `@color/bg_app`
- No crear layouts ni Activities en esta tarea

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-2-report.md`.
