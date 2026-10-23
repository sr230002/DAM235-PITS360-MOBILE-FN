# Task F1.3 — BottomNav 3 roles

## Qué es esto

Ola 1 de Pits360. Crear menús BottomNav para 3 roles + ColorStateList.

## Requisitos exactos

### `app/src/main/res/menu/bottom_nav_cliente.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/c1_home" android:icon="@drawable/ic_home" android:title="Inicio" />
    <item android:id="@+id/c2_garaje" android:icon="@drawable/ic_directions_car" android:title="Garaje" />
    <item android:id="@+id/c8_mis_ordenes" android:icon="@drawable/ic_calendar_month" android:title="Citas" />
    <item android:id="@+id/c5_directorio" android:icon="@drawable/ic_build" android:title="Talleres" />
    <item android:id="@+id/c10_perfil" android:icon="@drawable/ic_person" android:title="Perfil" />
</menu>
```

### `app/src/main/res/menu/bottom_nav_tecnico.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/t1_ordenes" android:icon="@drawable/ic_assignment" android:title="Ordenes" />
    <item android:id="@+id/t2_taller" android:icon="@drawable/ic_build" android:title="Taller" />
    <item android:id="@+id/t3_perfil" android:icon="@drawable/ic_person" android:title="Perfil" />
</menu>
```

### `app/src/main/res/menu/bottom_nav_admin.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/d1_dashboard" android:icon="@drawable/ic_home" android:title="Inicio" />
    <item android:id="@+id/d2_solicitudes" android:icon="@drawable/ic_inbox" android:title="Solicitudes" />
    <item android:id="@+id/d3_ordenes" android:icon="@drawable/ic_build" android:title="Ordenes" />
    <item android:id="@+id/d6_catalogo" android:icon="@drawable/ic_calendar_month" android:title="Catalog." />
    <item android:id="@+id/d7_configuracion" android:icon="@drawable/ic_person" android:title="Config." />
</menu>
```

### `app/src/main/res/color/bottom_nav_tint.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:color="@color/action_primary" android:state_checked="true" />
    <item android:color="@color/text_muted" />
</selector>
```

## Restricciones

- No editar `DAM235-PITS360`
- Labels exactos del blueprint (no expandir "Catalog." → "Catálogo")

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-3-report.md`.
