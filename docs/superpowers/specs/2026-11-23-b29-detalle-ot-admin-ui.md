# B29 — Detalle OT Admin: UI + selector de técnico (spec de integración)

Solo recursos. Layouts rediseñados y listos; el wiring Java queda para el coder.

## Archivos

| Archivo | Estado |
|---|---|
| `res/layout/fragment_detalle_ot_admin.xml` | rediseñado, **38 ids intactos** |
| `res/layout/fragment_dashboard_admin.xml` | KPIs pulidas, ids intactos |
| `res/layout/bottom_sheet_tecnicos.xml` | nuevo |
| `res/layout/item_tecnico_select.xml` | nuevo |
| `res/drawable/bg_chip_action.xml` | nuevo (ripple + chip de marca) |
| `res/drawable/bg_select_row.xml`, `bg_select_row_on.xml` | nuevo (selector `state_activated`) |
| `res/color/tint_check_tecnico.xml` | nuevo (check tintado por `state_activated`) |
| `res/values/strings_admin.xml` | +`adm4_tec_sheet_cerrar` ("Cerrar") |

## Ids nuevos (no pisan ninguno existente)

`fragment_detalle_ot_admin.xml`

- `pb_avance` — `ProgressBar` horizontal, `visibility="gone"` hasta cablear.
- `row_tecnico` — fila completa del técnico, clicable (target ≥ 64dp).

`bottom_sheet_tecnicos.xml`

- `rv_tecnicos` (RecyclerView, `LinearLayoutManager` ya declarado)
- `box_cargando`, `box_vacio`, `btn_cerrar_tecnicos`

`item_tecnico_select.xml`

- `tv_tecnico_ini`, `tv_tecnico_nombre`, `tv_tecnico_detalle`, `tv_tecnico_estado` (gone), `iv_tecnico_check`

## Wiring mínimo en `DetalleOtAdminFragment`

Avance real (en `pintar()`):

```java
binding.pbAvance.setProgress(orden.avance != null ? orden.avance : 0, false);
binding.pbAvance.setVisibility(View.VISIBLE);
```

Fila del técnico (en `onViewCreated`, junto a los listeners actuales):

```java
binding.rowTecnico.setOnClickListener(v -> mostrarDialogoTecnicos());
```

`tv_reasignar` e `iv_tecnico_menu` ya tienen listener: no cambian. La fila es solo un
target táctil más grande; no sustituye a los otros dos.

## Bottom sheet de técnicos

`BottomSheetDialogFragment` mínimo, misma forma que `PagoSheetFragment`:

```java
public class TecnicosSheetFragment extends BottomSheetDialogFragment {
    public static final String RESULT_KEY = "tecnico_elegido";
    public static final String ARG_TALLER = "tallerId";
    public static final String ARG_ACTUAL = "tecnicoId";

    @Override
    public View onCreateView(...) {
        Binding b = BottomSheetTecnicosBinding.inflate(inflater, container, false);
        // estado inicial: cargando
        b.boxCargando.setVisibility(View.VISIBLE);
        b.rvTecnicos.setVisibility(View.GONE);
        TecnicosAdapter adapter = new TecnicosAdapter(t -> {
            Bundle r = new Bundle();
            r.putString(RESULT_KEY, t.id);
            getParentFragmentManager().setFragmentResult(RESULT_KEY, r);
            dismiss();
        });
        b.rvTecnicos.setAdapter(adapter);
        b.btnCerrarTecnicos.setOnClickListener(v -> dismiss());
        workflow.tecnicos(tallerId, new Callback<List<Tecnico>>() { /* llena o vacío */ });
        return b.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        View sheet = getDialog() == null ? null
                : getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (sheet != null) {
            BottomSheetBehavior<View> comportamiento = BottomSheetBehavior.from(sheet);
            comportamiento.setState(BottomSheetBehavior.STATE_EXPANDED);
            comportamiento.setSkipCollapsed(true);
        }
    }
}
```

Mostrar: `TecnicosSheetFragment.newInstance(orden.tallerId, orden.tecnicoId).show(...)`.
El layout raíz ya pinta `@color/bg_app`; no hace falta theme overlay. Si se quiere
fondo del sheet con tokens, añadir en el tema (opcional, no incluido):

```xml
<item name="bottomSheetStyle">@style/Widget.Pits360.BottomSheet</item>
```

Resultado: el detalle escucha con `setFragmentResultListener(RESULT_KEY, ...)` y llama
al `asignar(tecnico)` existente (ya hace `Snackbar` + `recargar()`).

## Selección: una sola llamada

`itemView.setActivated(...)` en `onBindViewHolder` pinta fondo (`bg_select_row`) y check
(`tint_check_tecnico`, propagado con `duplicateParentState`). Nada más por vista.

```java
boolean activo = t.id != null && t.id.equals(seleccionadoId);
holder.itemView.setActivated(activo);
holder.nombre.setText(t.nombre);
holder.detalle.setText(t.email != null ? t.email : ""); // Tecnico no trae especialidad
holder.ini.setText(iniciales(t.nombre));                 // mismo helper del fragment
holder.itemView.setOnClickListener(v -> onPick.onPick(t));
```

`tv_tecnico_estado` queda `gone`: el modelo `Tecnico` no tiene estado. Encenderlo solo
si el backend lo añade.

## Estados del sheet

| Estado | Quién |
|---|---|
| Cargando | `box_cargando` VISIBLE, `rv_tecnicos` GONE (mientras corre `workflow.tecnicos`) |
| Con técnicos | `rv_tecnicos` VISIBLE, `box_cargando` y `box_vacio` GONE |
| Vacío (taller sin técnicos) | `box_vacio` VISIBLE, `rv_tecnicos` GONE (mensaje `admin_detalle_sin_tecnicos`) |
| Error de red | mismo `Snackbar` que hoy, y `box_vacio` no se muestra |

## Límites conocidos

- `pb_avance` nace `gone`: sin wiring mostraría 0% y contradiría el texto "Avance: N%".
- Lista del sheet `wrap_content`: pasada de ~10 técnicos se sale de pantalla; fijar 420dp
  y `nestedScroll` si un taller crece (comentario `shortcut:` en el XML).
- Los colores por estado de `tv_op_estado` (éxito/peligro) no se pueden pintar sin
  wiring: hoy es chip de marca (`action_subtle` + `text_action_strong`).

## Tokens y contraste (AA)

- Chip estado / botón "Asignar técnico": `text_action_strong` sobre `action_subtle`
  → 4.9:1 claro, 8.7:1 oscuro.
- Cancelar (tonal): `status_danger` sobre `status_danger_bg` → 7.3:1 claro, 5.3:1 oscuro.
- Timeline y filas: `text_primary` / `text_muted` sobre `bg_app` dentro de la card
  (`bg_surface`) → ≥ 5.7:1 en ambos modos.
- Total OT: `text_primary` 24sp (antes `text_avatar` naranja, 2.2:1 → fallaba AA).
- Touch: filas del sheet ≥ 64dp, dock 48dp, fila técnico ≥ 64dp, botón cerrar 40dp.
- Ripple: `?attr/selectableItemBackground` / `colorControlHighlight` en chips y filas.
  Sin animaciones propias: no hay scale ni duraciones que respetar en XML.
