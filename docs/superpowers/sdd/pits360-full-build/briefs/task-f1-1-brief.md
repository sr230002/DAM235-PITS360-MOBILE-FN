# Task F1.1 — Navigation Component setup

## Qué es esto

Ola 1 de Pits360. Configurar Navigation Component para Single Activity + Fragmentos.

## Requisitos exactos

### `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <application
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.Pits360">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### `app/src/main/res/navigation/nav_graph.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/nav_graph"
    app:startDestination="@id/splashFragment">

    <fragment
        android:id="@+id/splashFragment"
        android:name="com.dramos.pits360.ui.auth.SplashFragment"
        android:label="Splash" />

    <fragment
        android:id="@+id/loginFragment"
        android:name="com.dramos.pits360.ui.auth.LoginFragment"
        android:label="Login" />

    <fragment
        android:id="@+id/registroFragment"
        android:name="com.dramos.pits360.ui.auth.RegistroFragment"
        android:label="Registro" />

    <fragment
        android:id="@+id/roleFragment"
        android:name="com.dramos.pits360.ui.role.RoleFragment"
        android:label="Role" />

</navigation>
```

### Dependencias en `app/build.gradle.kts`

Agregar al bloque `dependencies`:
```kotlin
implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
implementation("androidx.navigation:navigation-ui-ktx:2.7.7")
```

## Restricciones

- No editar `DAM235-PITS360`
- No crear Fragmentos aún (solo nav_graph)
- Package: `com.dramos.pits360`

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-1-report.md`.
