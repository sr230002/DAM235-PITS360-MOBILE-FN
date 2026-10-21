# Task F2.2 — Login

## Qué es esto

Ola 1 de Pits360. Pantalla login con 2 inputs, CTA, link registro, offline pill.

## Blueprint

`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\01-auth\a1-login.html`

## Requisitos exactos

### `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java`

```java
package com.dramos.pits360.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.dramos.pits360.R;
import com.dramos.pits360.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnLogin.setOnClickListener(v -> {
            // Mock: navegar a role fragment
            Navigation.findNavController(v).navigate(R.id.roleFragment);
        });
        binding.linkRegistro.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.registroFragment);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
```

### `app/src/main/res/layout/fragment_login.xml`

Layout vertical centrado con:
- Logo (reusar de splash)
- Título "Iniciar Sesion", TextAppearance.Pits360.Body
- Input correo: `TextInputLayout` + `TextInputEditText`, hint "Correo", icon mail_shield
- Input contraseña: `TextInputLayout` + `TextInputEditText`, hint "Contranseña" (verbatim blueprint), icon lock, passwordToggle
- Link "¿Olvidaste tu contraseña?", TextAppearance.Pits360.Caption
- Botón "Ingresar": `MaterialButton`, action_primary, texto 16sp bold, icon check_circle
- Link "¿No tienes cuenta?  Regístrate", TextAppearance.Pits360.Label
- Pill offline: "Modo offline disponible", icon cloud_done, borde border_input

### Strings

```xml
<string name="login_title">Iniciar Sesion</string>
<string name="login_email">Correo</string>
<string name="login_password">Contranseña</string>
<string name="login_forgot">¿Olvidaste tu contraseña?</string>
<string name="login_cta">Ingresar</string>
<string name="login_register">¿No tienes cuenta?  Regístrate</string>
<string name="login_offline">Modo offline disponible</string>
```

## Restricciones

- No editar `DAM235-PITS360`
- Copy verbatim del blueprint (incluye typo "Contranseña")
- ViewBinding habilitado

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f2-2-report.md`.
