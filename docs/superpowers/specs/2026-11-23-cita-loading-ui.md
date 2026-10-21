# Cita cliente y estados de carga

## Alcance

Recursos XML sin lógica Java ni dependencias nuevas. La pantalla `fragment_cita_detalle.xml`
mantiene contenido, loading y empty en el mismo espacio para evitar saltos de layout.

## Componentes reutilizables

| Recurso | Uso |
| --- | --- |
| `view_skeleton_row.xml` | Lista: inflar tres filas en contenedor de lista o usar como hijos temporales del `RecyclerView`. |
| `view_skeleton_card.xml` | Detalle de vehículo, taller u orden. Mantener proporción visual 16:9. |
| `view_loading_inline.xml` | Fetch corto o acción de botón. Mantenerlo dentro del botón o dock, no sustituir lista completa. |
| `view_empty_state.xml` | Lista o detalle sin datos. Mostrar título, subtítulo y botón solo cuando exista acción. |
| `pulse_alpha.xml` | Aplicar al contenedor skeleton. Pulso sutil de `900ms`; detenerlo al mostrar contenido o empty. |

Skeleton no debe animar cada bloque por separado. En listas usar filas skeleton, no spinner
eterno. Mantener pulso estático o de duración igual o menor que `1s`; respetar reduced motion
desactivando animator desde código cuando corresponda.

## Máquina de estados

`box_loading` visible durante fetch. `box_content` visible con datos. `box_empty` visible
cuando respuesta válida no contiene cita. Usar `box_states` con `minHeight="480dp"` y
`box_content` con `fillViewport` para conservar geometría.

En listas, mostrar `view_skeleton_row` ×3 dentro del mismo contenedor que reemplazará la lista.
En detalles, mostrar `view_skeleton_card`. En acciones cortas, inflar
`view_loading_inline` dentro del botón o dock y conservar ancho del control.

## Pantalla detalle

`fragment_cita_detalle.xml` expone estos ids:

`tv_cita_estado`, `tv_cita_fecha`, `tv_cita_taller`, `tv_cita_taller_direccion`,
`tv_cita_servicio`, `tv_cita_vehiculo`, `tv_cita_placa`, `btn_llamar_taller`,
`btn_waze_taller`, `card_orden_cita`, `tv_ot_numero`, `tv_ot_estado`, `tv_ot_tecnico`,
`tv_ot_tecnico_ini`, `btn_ver_ot`, `container_timeline`, `box_loading`, `box_empty`,
`box_content`, `btn_agendar`.

Java pinta `tv_cita_fecha` en formato 12h. Java muestra `card_orden_cita` solo para
`CONVERTIDA`. Java rellena iniciales o `Sin técnico asignado`.

`container_timeline` conserva patrón vertical con padding del timeline existente. Hitos:
creación, confirmación/programación y conversión cuando aplique.

## Mapeo estado → chip

| Estado | Fondo | Texto |
| --- | --- | --- |
| `PROGRAMADA` | `status_info_bg` | `status_info` |
| `CONFIRMADA` | `status_success_bg` | `status_success` |
| `CONVERTIDA` | `action_subtle` | `text_action_strong` |
| `CANCELADA` | `status_danger_bg` | `status_danger` |
| `RECHAZADA` | `status_danger_bg` | `status_danger` |

En dark mode usar los mismos tokens. No fijar colores hex en Java.

## Antes → Después

| Antes | Después | Por qué |
| --- | --- | --- |
| Spinner genérico para listas | Tres `view_skeleton_row` | Expone estructura y reduce sensación de bloqueo. |
| Detalle cambia altura al cargar | `box_states` con `minHeight` | Evita saltos visuales. |
| Skeleton sin forma común | `bg_skeleton_block` | Unifica radio y contraste en light/dark. |
| Card de cita con `FrameLayout` sin clipping | `MaterialCardView` con radio `14dp` | El borde y acento respetan esquinas. |
| Acento rectangular sobresaliente | `bg_accent_left_rounded` | Mantiene acento dentro de radio de card. |
| Fetch corto sin contexto | `view_loading_inline` | Reserva espacio del control y comunica acción. |
| Empty ad hoc por pantalla | `view_empty_state` | Normaliza icono, jerarquía y CTA. |
| Timeline sin espacio consistente | `container_timeline` con padding | Conserva patrón visual del widget existente. |

## Integración mínima

Inflar solo el componente de estado dentro del contenedor existente. No cambiar contratos
de datos. En `item_mi_cita.xml` se conservan `tv_fecha`, `tv_taller`, `tv_servicio`,
`tv_placa` y `tv_estado` para `CitaAdapter`.
