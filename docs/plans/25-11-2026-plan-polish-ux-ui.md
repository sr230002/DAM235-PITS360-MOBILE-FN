# Plan polish UX/UI — 25/11/2026

Contexto: auditoría visual con emulador (`Pixel_10_Pro_XL`) sobre los 3 formularios admin,
selectores, modales y loading. E2E "todo desde cero" ya verificado (sucursal, servicio,
horarios, técnico, cita, conversión a OT, asignación).

## Hallazgos y decisiones

| ID | Hallazgo | Decisión |
|----|----------|----------|
| F1 | API devuelve `08:00:00`; los botones de hora del editor clipean a `08:` | Normalizar a `HH:mm` al pintar |
| F2 | Modal de hora es `TimePickerDialog` legacy, botones "Cancel/OK" en inglés, 24 h | `MaterialTimePicker` M3, 12 h, "Aceptar/Cancelar" |
| F3 | Checkbox "Acepto la política" no bloquea Confirmar Reserva | **Obligatorio** (elegido por el usuario) |
| F4 | Form servicio: placeholder de foto = chevron gris gigante; hints sin label flotante | Unificar al patrón del form taller |
| F5 | Form técnico plano, sin cards ni asteriscos (3 forms hermanos con 3 estilos) | Unificar al patrón del form taller |
| F6 | Validación horaria compara strings (`compareTo`) con formatos mezclados | Comparar minutos numéricos |
| F7 | "Agendar" en Home/Mis Citas/detalle cita navega a paso 1 sin taller ni servicio → snackbar "Selecciona un servicio" y callejón sin salida | Home y Mis Citas → Directorio de talleres; detalle cita → paso 1 con args de la cita |
| F8 | Botones de hora clipean `08:` (72dp fijo + padding M3) y el picker usa contenedores lavanda/rosa por defecto | `minWidth` 76dp + padding 10dp; theme overlay naranja |

## Tablero

| ID | Tarea | Agente | Archivos | Deps | Estado | Sesión |
|----|-------|--------|----------|------|--------|--------|
| T1 | Horarios: normalizar HH:mm + MaterialTimePicker 12h + validación por minutos | patcher | `HorarioTallerFragment.java`, `HorarioEditorAdapter.java`, `strings.xml` | — | hecho | ses_dea8c960effe489V2MXIx4kBMZ |
| T2 | Unificar `fragment_servicio_form.xml` y `fragment_tecnico_form.xml` al patrón de `fragment_taller_form.xml` | mobile-coder | 2 layouts (+`bg_foto_placeholder.xml`) | — | hecho | ses_dea8c9607ffekbpxXocOJuc2rq |
| T3 | Checkbox política obligatorio (snackbar + foco, sin enviar) | patcher | `ReservaPaso3Fragment.java` | T1 | hecho | ses_dea8ac199ffeUL77HFrsATFjAy |
| T4 | Build + tests JVM | validator | — | T1, T2, T3 | hecho | ses_dea877dceffeipW1vh5FeYLeCe |
| T5 | Instalar APK y verificar en emulador (horarios, forms, paso 3) | orquestador | — | T4 | hecho | — |
| T6 | Revisión final | reviewer | diff | T5, T10 | hecho — VEREDICTO: APROBADO | ses_dea65ef19ffeMGoJjJOxbmcVwI |
| T13 | Fixes del veredicto: crash rotación, a11y/target de botones, servicio pegado entre talleres, rol de detalle cita, reset de estado, nav popUpTo | patcher x2 | `HorarioTallerFragment.java`, `item_horario_editor.xml`, `ReservaViewModel.java`, `MainActivity.java`, `CitaDetalleFragment.java`, `nav_graph.xml` | T6 | hecho (verificado en emulador) | ses_dea5ff541ffeDQEsOYoYBpW5BI / ses_dea5ff53bffe2xa51amiA0tGD2 |
| T7 | Horarios: ancho de botones + theme overlay naranja del picker (F8) | patcher | `item_horario_editor.xml`, `themes.xml`, `HorarioTallerFragment.java` | T1 | hecho | ses_dea8459c6ffes7F231oPp1Aojp |
| T8 | Servicio: quitar doble borde, alinear Categoría, unidad `(min)` | mobile-coder | `fragment_servicio_form.xml` | T2 | hecho | ses_dea8c9607ffekbpxXocOJuc2rq |
| T9 | Dead-end de Agendar: Home/Mis Citas/detalle cita (F7) | patcher | `HomeFragment.java`, `MisCitasFragment.java`, `CitaDetalleFragment.java`, `nav_graph.xml` | — | hecho | ses_dea8063bbffexl6P6E8GI2hTtB |
| T11 | Taller sin servicios: botón "Ver otros talleres" en paso 1 | patcher | `fragment_reserva_paso1.xml`, `ReservaPaso1Fragment.java`, `nav_graph.xml`, `strings.xml` | T9 | en_curso | ses_dea6fbdb6ffeJJwM1HlvCGWIKL |
| T10 | Build + tests del segundo lote y re-verificación visual | validator + orquestador | — | T7, T8, T9 | hecho | ses_dea6b9653ffeH94s7JFATDKaWi |
| T12 | Label "Categoría" desalineado (padding del ACTV) y tema final del picker (tertiary/surfaceContainerHigh) | mobile-coder + patcher | `fragment_servicio_form.xml`, `themes.xml`, `values-night/themes.xml` | T8, T7 | hecho | ses_dea6cce35ffeVqnDeqj7mEz451 / ses_dea8459c6ffes7F231oPp1Aojp |

## Criterios de cierre

- `gradlew assembleDebug` y `gradlew test` verdes.
- En emulador: horas `08:00` sin segundos ni clipping; modal M3 12 h con Aceptar/Cancelar;
  forms servicio y técnico con cards/secciones/asteriscos; Confirmar deshabilitado sin aceptar.
- Screenshots de evidencia en `%TEMP%\opencode\pits360-audit\screens\` (números 31+).
