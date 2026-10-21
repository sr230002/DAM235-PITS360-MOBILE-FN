# Task F1.4 — TopAppBar reutilizable

## Qué es esto

Ola 1 de Pits360. Crear layout TopAppBar reutilizable.

## Requisitos exactos

### `app/src/main/res/layout/pits360_top_app_bar.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<com.google.android.material.appbar.MaterialToolbar
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/top_app_bar"
    android:layout_width="match_parent"
    android:layout_height="@dimen/pits360_top_app_bar_height"
    android:background="@color/bg_app"
    app:navigationIconTint="@color/icon_default"
    app:titleTextColor="@color/text_primary"
    app:titleTextAppearance="@style/TextAppearance.Pits360.Title" />
```

## Restricciones

- No editar `DAM235-PITS360`
- No crear Fragmentos

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-4-report.md`.
