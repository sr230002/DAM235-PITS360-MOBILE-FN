# Task F0.6 — Drawables base

## Qué es esto

Ola 0 de Pits360. Crear drawables reutilizables para app Android.

## Requisitos exactos

### `app/src/main/res/drawable/bg_pill.xml` — Fondo de pill/badge

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="@color/bg_subtle" />
    <corners android:radius="12dp" />
</shape>
```

### `app/src/main/res/drawable/bg_card.xml` — Fondo de card

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="@color/bg_surface" />
    <corners android:radius="16dp" />
    <stroke android:width="1dp" android:color="@color/border_default" />
</shape>
```

### `app/src/main/res/drawable/bg_button_primary.xml` — Botón primario

```xml
<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="@color/action_pressed" />
            <corners android:radius="12dp" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="@color/action_primary" />
            <corners android:radius="12dp" />
        </shape>
    </item>
</selector>
```

### `app/src/main/res/drawable/bg_button_secondary.xml` — Botón secundario

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="@color/bg_surface" />
    <corners android:radius="12dp" />
    <stroke android:width="1dp" android:color="@color/border_default" />
</shape>
```

### `app/src/main/res/drawable/bg_input.xml` — Fondo de input

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="@color/bg_surface" />
    <corners android:radius="12dp" />
    <stroke android:width="1dp" android:color="@color/border_input" />
</shape>
```

### `app/src/main/res/drawable/bg_chip.xml` — Fondo de chip

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="@color/action_subtle" />
    <corners android:radius="8dp" />
</shape>
```

### `app/src/main/res/drawable/bg_avatar.xml` — Fondo de avatar circular

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <solid android:color="@color/action_subtle" />
</shape>
```

### `app/src/main/res/drawable/ic_notification_dot.xml` — Punto de notificación

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="oval">
    <solid android:color="@color/status_danger" />
    <size android:width="8dp" android:height="8dp" />
</shape>
```

## Restricciones

- No editar `DAM235-PITS360`
- No crear layouts

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f0-6-report.md`.
