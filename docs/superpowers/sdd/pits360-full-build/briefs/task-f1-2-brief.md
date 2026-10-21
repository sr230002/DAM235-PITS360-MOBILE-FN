# Task F1.2 — MainActivity refactor

## Qué es esto

Ola 1 de Pits360. Refactorizar MainActivity para usar NavHostFragment + BottomNav dinámico.

## Requisitos exactos

### `app/src/main/java/com/dramos/pits360/MainActivity.java`

```java
package com.dramos.pits360;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private NavController navController;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHostFragment.getNavController();

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setVisibility(android.view.View.GONE);
    }

    public NavController getNavController() {
        return navController;
    }

    public BottomNavigationView getBottomNav() {
        return bottomNav;
    }
}
```

### `app/src/main/res/layout/activity_main.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/bg_app">

    <androidx.fragment.app.FragmentContainerView
        android:id="@+id/nav_host_fragment"
        android:name="androidx.navigation.fragment.NavHostFragment"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:defaultNavHost="true"
        app:navGraph="@navigation/nav_graph" />

    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottom_nav"
        android:layout_width="match_parent"
        android:layout_height="@dimen/pits360_bottom_nav_height"
        android:layout_gravity="bottom"
        android:visibility="gone"
        app:menu="@menu/bottom_nav_cliente" />

</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

## Restricciones

- No editar `DAM235-PITS360`
- No crear Fragmentos aún
- Usar `BottomNavigationView` de Material 3

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f1-2-report.md`.
