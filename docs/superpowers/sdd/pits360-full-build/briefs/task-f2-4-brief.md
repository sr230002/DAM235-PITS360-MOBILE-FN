# Task F2.4 — Post-auth Role Container

## Qué es esto

Ola 1 de Pits360. Container que muestra BottomNav según rol y navega a primera pantalla.

## Requisitos exactos

### `app/src/main/java/com/dramos/pits360/ui/role/RoleFragment.java`

```java
package com.dramos.pits360.ui.role;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.dramos.pits360.R;
import com.dramos.pits360.databinding.FragmentRoleBinding;

public class RoleFragment extends Fragment {

    private FragmentRoleBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRoleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Mock: rol cliente por defecto
        binding.bottomNav.setVisibility(View.VISIBLE);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            // Navegación por role se implementa en F3+
            return true;
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
```

### `app/src/main/res/layout/fragment_role.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.coordinatorlayout.widget.CoordinatorLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/bg_app">

    <androidx.fragment.app.FragmentContainerView
        android:id="@+id/role_nav_host"
        android:name="androidx.navigation.fragment.NavHostFragment"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:defaultNavHost="false" />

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
- BottomNav visible solo en RoleFragment
- Mock: rol cliente por defecto

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f2-4-report.md`.
