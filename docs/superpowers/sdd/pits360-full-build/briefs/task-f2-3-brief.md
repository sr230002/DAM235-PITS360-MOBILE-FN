# Task F2.3 — Registro

## Qué es esto

Ola 1 de Pits360. Pantalla registro con 5 inputs, Dark theme, feature card.

## Blueprint

`C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360\pits360-v2-space\figma\html\screens\01-auth\a2-registro.html`

## Requisitos exactos

### `app/src/main/java/com/dramos/pits360/ui/auth/RegistroFragment.java`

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
import com.dramos.pits360.databinding.FragmentRegistroBinding;

public class RegistroFragment extends Fragment {

    private FragmentRegistroBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegistroBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnRegistro.setOnClickListener(v -> {
            Navigation.findNavController(v).navigate(R.id.roleFragment);
        });
        binding.linkLogin.setOnClickListener(v -> {
            Navigation.findNavController(v).popBackStack();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
```

### `app/src/main/res/layout/fragment_registro.xml`

Layout vertical con:
- TopAppBar con back (usar `pits360_top_app_bar.xml` include)
- Logo + "Pits360" + tagline
- Título "Crear cuenta", subtítulo "Completa tus datos para registrar tu taller y comenzar"
- Input nombre completo (icon person)
- Input correo electrónico (icon mail_shield)
- Input teléfono celular (icon phone)
- Input contraseña (icon lock)
- Input confirmar contraseña (icon lock)
- Checkbox "Acepto los Términos de Servicio y la Política de Privacidad de Pits360."
- Botón "Registrarme" (icon check_circle)
- Link "¿Ya tienes cuenta?  Inicia sesión"
- Feature card: "Diseñado para Operaciones de Taller" + descripción

### Strings

```xml
<string name="registro_title">Crear cuenta</string>
<string name="registro_subtitle">Completa tus datos para registrar tu taller y comenzar</string>
<string name="registro_nombre">Nombre completo</string>
<string name="registro_email">Correo electrónico</string>
<string name="registro_telefono">Teléfono celular</string>
<string name="registro_password">Contraseña</string>
<string name="registro_confirm">Confirmar contraseña</string>
<string name="registro_terms">Acepto los Términos de Servicio y la Política de Privacidad de Pits360.</string>
<string name="registro_cta">Registrarme</string>
<string name="registro_login">¿Ya tienes cuenta?  Inicia sesión</string>
<string name="registro_feature_title">Diseñado para Operaciones de Taller</string>
<string name="registro_feature_body">Órdenes de servicio, control de inventario y fichas de clientes en un solo panel táctil.</string>
```

## Restricciones

- No editar `DAM235-PITS360`
- Copy verbatim del blueprint
- Dark theme es el único validado por diseñador

## Reporte

Crear reporte en `docs/superpowers/sdd/pits360-full-build/reports/task-f2-3-report.md`.
