# Task F2.1 — Splash

## Qué es esto

Ola 1 de Pits360. Pantalla splash con logo animado y auto-navegación a Login.

## Blueprint

`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\01-auth\splash.html`

## Requisitos exactos

### `app/src/main/java/com/dramos/pits360/ui/auth/SplashFragment.java`

```java
package com.dramos.pits360.ui.auth;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;

public class SplashFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_splash, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isAdded()) {
                Navigation.findNavController(view).navigate(R.id.loginFragment);
            }
        }, 2000);
    }
}
```

### `app/src/main/res/layout/fragment_splash.xml`

Layout vertical centrado con:
- Logo: `ImageView` 64dp, background `@drawable/bg_logo` (rounded 16dp, action_primary), icono centrado
- Texto "Pits" (text_primary) + "360" (action_primary), TextAppearance.Pits360.Display
- Tagline "Gestión Integral Automotriz", TextAppearance.Pits360.Caption
- Progress bar: 192dp ancho, 4dp alto, action_primary
- Texto "Sincronizando operaciones...", TextAppearance.Pits360.Body
- Badge "PITS360 ENTERPRISE v3.4" con borde

### Drawables necesarios

- `bg_logo.xml`: shape rectangle, solid action_primary, corners 16dp
- `ic_logo_glyph.xml`: vector 25x26 (placeholder: circle blanco)

## Restricciones

- No editar `DAM235-PITS360`
- Usar Navigation Component para nav
- Auto-nav 2 segundos

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f2-1-report.md`.
