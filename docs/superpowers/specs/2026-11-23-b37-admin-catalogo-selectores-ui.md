# B37 — Catálogo y selectores admin

## Integración del selector de talleres

Reemplazar `AlertDialog.setItems(...)` de `CatalogoFragment.pedirTaller(...)` por
`BottomSheetDialogFragment` usando `R.layout.bottom_sheet_talleres`.

### Contrato de vistas

- `rv_talleres`: lista con `item_taller_select`.
- `btn_cerrar_talleres`: cierra el sheet.
- `box_cargando` y `box_vacio`: estados opcionales.
- `item_taller`: fila activable con `setActivated(...)`.
- `tv_taller_ini`: iniciales del taller.
- `tv_taller_nombre`: `Taller.nombre`.
- `tv_taller_detalle`: ciudad y/o dirección.
- `iv_taller_check`: check visible mediante `state_activated`.

Al pulsar una fila, devolver:

```java
Bundle result = new Bundle();
result.putString("tallerId", taller.id);
getParentFragmentManager().setFragmentResult("taller_elegido", result);
dismiss();
```

Registrar el listener con la clave exacta `taller_elegido`. El callback existente
debe continuar llamando `navegarServicioForm(tallerId, servicioId)`.

## Categoría

`fragment_servicio_form.xml` mantiene `til_categoria` y `et_categoria`.
`et_categoria` ahora es `MaterialAutoCompleteTextView`; el binding existente sigue
siendo compatible porque el control hereda de `EditText`.

Usar lista fija:

```java
String[] categorias = {"Mantenimiento", "Diagnóstico", "Reparación", "Neumáticos"};
```

Asignar `ArrayAdapter<String>` al control y abrir opciones desde el campo.
Al editar, cargar `servicio.categoria` después de asignar adapter:

```java
binding.etCategoria.setText(servicio.categoria, false);
```

No sobrescribir una categoría existente con el primer elemento de la lista.
La lista no cambia contrato de datos: se sigue guardando `texto(binding.etCategoria)`.

## Diseño y estados

- Buscador catálogo: geometría exacta de `fragment_ordenes_admin.xml`, `36dp`,
  `12dp` superior, `16dp` horizontal, lupa de `18dp` y filtro separado de `36dp`.
- Sheet: fondo `bg_app`, handle de `48dp × 6dp`, filas de mínimo `64dp`.
- Selección: `bg_select_row` y `tint_check_tecnico` reaccionan a
  `state_activated`.
- Vacío: `box_vacio` con `cat_sin_talleres`.
- Carga: `box_cargando` con `ProgressBar`.
