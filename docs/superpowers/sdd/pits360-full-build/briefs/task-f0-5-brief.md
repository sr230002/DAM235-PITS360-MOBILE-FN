# Task F0.5 — Iconos Material Symbols

## Qué es esto

Ola 0 de Pits360. Crear sistema de iconos para app Android.

## Decisión de implementación

Usar **webfont Material Symbols Outlined** vía `TextView` con `fontFamily`. Es más simple que 132 archivos ImageVector y el blueprint lo respalda como Opción A.

## Requisitos exactos

### `app/src/main/res/font/material_symbols.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<font-family xmlns:app="http://schemas.android.com/apk/res-auto">
    <font app:font="@font/material_symbols_outlined"
        app:fontProviderAuthority="com.google.android.gms.fonts"
        app:fontProviderPackage="com.google.android.gms"
        app:fontProviderQuery="name=Material+Symbols+Outlined&amp;weight=400"
        app:fontProviderCerts="@array/com_google_android_gms_fonts_certs" />
</font-family>
```

### `app/src/main/res/values/arrays.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <array name="com_google_android_gms_fonts_certs">
        <item>@array/com_google_android_gms_fonts_certs_dev</item>
        <item>@array/com_google_android_gms_fonts_certs_prod</item>
    </array>
    <array name="com_google_android_gms_fonts_certs_dev">
        <item>...</item>
    </array>
    <array name="com_google_android_gms_fonts_certs_prod">
        <item>...</item>
    </array>
</resources>
```

### Fuente Material Symbols Outlined

Descargar `MaterialSymbolsOutlined.ttf` de Google Fonts o GitHub. Colocar en `app/src/main/res/font/material_symbols_outlined.ttf`.

Si no se puede descargar, crear placeholder con `sans-serif` y reportar concern.

## Nombres de icono

Los 132 nombres son los nombres de ligadura de Material Symbols (verbatim de Figma):
`account_balance`, `account_circle`, `add`, `add_a_photo`, ... (lista completa en `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\assets\raw\components.json`)

## Restricciones

- No editar `DAM235-PITS360`
- No crear layouts

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-5-report.md`.
