# B43 — Configuración: selectores y formularios

## Archivos UI

- `res/layout/bottom_sheet_lista.xml`: shell genérico.
- `res/layout/item_lista_select.xml`: fila de 64dp, icono opcional y selección activada.
- `res/layout/fragment_tecnico_form.xml`: conserva `top_app_bar`, `til_nombre`, `et_nombre`, `til_email`, `et_email`, `til_password`, `et_password`, `til_telefono`, `et_telefono`, `progress` y `btn_guardar`.
- `res/layout/fragment_horario_taller.xml`: conserva `top_app_bar`, `recycler_horarios`, `progress` y `btn_guardar`.
- `res/layout/item_horario_editor.xml`: conserva `tv_dia`, `sw_activo`, `btn_inicio` y `btn_fin`.

## Adapter genérico

Infla `bottom_sheet_lista.xml` y `item_lista_select.xml` para talleres, servicios y técnicos.

- Título: `tv_titulo`.
- Subtítulo opcional: `tv_subtitulo`; ocúltalo cuando no exista.
- Icono opcional: `iv_icono`; ocúltalo cuando no exista.
- Selección: `itemView.setActivated(item.id == seleccionadoId)`.
- Fila seleccionada: `bg_select_row_on` mediante `bg_select_row`.
- Resultado sugerido: Fragment Result API con key `"item_elegido"`.
- Payload recomendado: `Bundle` con `"tipo"`, `"id"`, `"titulo"` y `"subtitulo"`.
- Cerrar: `btn_cerrar`.
- Estados: alternar `rv_items`, `box_cargando` y `box_vacio`; no mostrar lista vacía bajo spinner.

## Técnico

`et_taller` y `til_taller` son ids nuevos para asignación. Admin global debe abrir selector genérico y escribir nombre/id; admin scoped debe mostrar taller fijo y deshabilitar selector. El backend sigue recibiendo `tallerId`.

Password mantiene `app:endIconMode="password_toggle"`. Campos obligatorios: nombre, email en alta, password en alta y teléfono, según validación Java existente.

## Horarios

`HorarioTallerFragment` crea siete DTO:

| Fila | `diaSemana` | `activo` | `horaInicio` | `horaFin` |
| --- | ---: | --- | --- | --- |
| Lunes | 1 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Martes | 2 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Miércoles | 3 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Jueves | 4 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Viernes | 5 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Sábado | 6 | `sw_activo` | `btn_inicio` | `btn_fin` |
| Domingo | 7 | `sw_activo` | `btn_inicio` | `btn_fin` |

Horas usan formato `HH:mm` de 24 horas. UI abre `TimePickerDialog`; no se añade máscara editable.

## Before → After

| Antes | Después | Por qué |
| --- | --- | --- |
| AlertDialog de lista simple | Bottom sheet con título, estados y cierre | Mantiene contexto y escala mejor en móvil |
| Tres layouts de selector distintos | `bottom_sheet_lista.xml` + `item_lista_select.xml` | Reduce divergencia visual y código adapter |
| Fila sin estado seleccionado común | `state_activated` + `bg_select_row_on` | Hace selección visible y consistente |
| Formulario técnico plano | Secciones “Datos personales” y “Asignación” | Agrupa tareas y mejora escaneo |
| Botón técnico de `40dp` | Botón de `48dp` | Cumple área táctil cómoda |
| Horario en tarjeta vertical | Fila card compacta de `56dp` | Permite comparar siete días rápidamente |
| Horas sin contrato visible | Mapeo explícito `diaSemana` 1–7 y `HH:mm` | Evita errores de integración |
| Accesos con iconos de `20dp` y texto pequeño | Iconos `24dp`, títulos `14sp`, subtítulos `12sp`, mínimo `56dp` | Refuerza jerarquía y accesibilidad |
