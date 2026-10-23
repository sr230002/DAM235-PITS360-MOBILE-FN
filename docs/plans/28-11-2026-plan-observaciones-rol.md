# Observaciones por rol — 28/11/2026

Respuestas a `[CONSULTA]`, plan y estado. App + API Pits360.

## Consultas (respondidas)

1. **Marca/modelo no listados** → El catálogo (`CatalogoVehiculos`) es solo sugerencia local; el campo **ya acepta texto libre** (`AnadirVehiculoFragment:425`) y solo valida no-vacío. No agregar `"Otros"` ni FK: no hay tabla de catálogo y un valor centinela añade fricción. Mejora aplicada: helper “Si no aparece, escríbela”.
2. **Bandera de color** → Hoy es **ornamental y local** (`SharedPreferences vehiculo_color_<id>`), no viaja a API/BD. Sirve para reconocer el auto en el garaje. Para que tenga valor funcional/sincronizado habría que añadir `vehiculos.color` en API; queda como decisión de producto.
3. **Errores fuera del viewport** → Combinar: scroll+focus al primer campo con error y snackbar “Revisa los campos marcados”, con botón en estado ocupado hasta la respuesta. Implementado.
4. **Flujo de técnicos** → El admin crea la cuenta completa (`POST /usuarios/tecnicos`). No hay auto-registro ni escalado cliente→técnico: control de rol/taller y prevención de escalada. Limitación: onboarding manual. Recomendación futura: invitación por correo (admin crea sin password). Reset por admin ya existe.
5. **Comentario en evidencia** → La API **ya acepta `descripcion`** en `POST /adjuntos`. Implementado en UI (diálogo + envío + render).

## 403 al aprobar una cita
El scoping del backend es correcto: 403 = cita de **otro taller** que el del admin. Origen real: caché Room de citas de una sesión anterior. Fix: invalidar caché de citas al cambiar sesión + mensaje claro + recarga.

## Tablero

| ID | Tarea | Agente | Estado |
|----|-------|--------|--------|
| R1 | Cliente: copiar VIN, scroll a error, garaje búsqueda, paso2 auto+loading, drawer con usuario, hints marca/modelo | mobile-coder | en_curso |
| R2 | Técnico: dark mode tarjetas, botón Terminar, loading nota/evidencia, caption en evidencias | mobile-coder | en_curso |
| R3 | API: `clienteFotoUrl` en citas | backend-coder | hecho (268 tests) |
| R4 | Admin: avatar en solicitudes, fix 403 (caché), pantalla Técnicos en sidebar | mobile-coder | en_curso |
| R5 | Unificar pantalla de perfil de los 3 roles | mobile-coder | pendiente |
| R6 | Build + tests + verificación emulador | orquestador | pendiente |

## R5 — diseño propuesto (antes de codificar)
Un solo `fragment_perfil.xml` basado en el perfil del cliente (foto arriba + tarjeta de datos + acciones), y un `PerfilUnificadoFragment` que:
- pinta avatar/nombre/email desde `TokenStore`/`PUT /perfil`;
- muestra secciones por rol: cliente (vehículos, métodos), técnico (turno, taller), admin (talleres);
- usa un único formulario de edición (no modal) y un único estilo de Cerrar sesión;
- mantiene `perfilClienteFragment`/`tecnicoPerfilFragment`/`perfilAdminFragment` como **alias** al mismo fragment hasta migrar navegación, para no romper deep links.

Riesgo: tocar navegación de 3 roles. Se hará con build + prueba en emulador por rol.

## Ronda 2 (28/11, tras prueba en S24)

| ID | Punto | Solución | Agente |
|----|-------|----------|--------|
| V1 | Admin técnica: no se puede editar desde la vista Técnicos | Click → `tecnicoFormFragment` con `tecnicoId` | mobile-coder |
| V2 | Cliente Mis citas sin orden | Orden `fecha DESC, hora DESC` en el segmento Citas | mobile-coder |
| V3 | Cerrar sesión no está al final | `view_perfil_acciones` al final en los 3 perfiles | mobile-coder (admin) |
| V4 | Admin no actualiza perfil (clave/foto/nombre) | `PUT /perfil` OK por API; bug de binding/visibilidad en `PerfilAdminFragment` + formularios compartidos | mobile-coder (admin) |
| V5 | Admin: separar perfil de configuración de taller | Mi Perfil = personal; Configuración = taller | mobile-coder (admin) |
| V6 | Técnico: scroll mueve filtros | Filtros fijos + RecyclerView con scroll propio | mobile-coder (cliente/técnico) |
| V7 | Técnico: chips no deseleccionan | Selección única con `setSelected(false)` en todos | mobile-coder (cliente/técnico) |
| V8 | Admin órdenes sin filtro Asignada ni orden | Chip ASIGNADA + orden fecha/numero DESC | mobile-coder (admin) |
| V9 | Admin no puede cambiar técnico ya asignado | API reasigna en RECIBIDA/ASIGNADA/EN_PROCESO, conserva avance; 409 en TERMINADA+ | backend-coder |
| V10 | Cierre final sin loading | Botón en “Procesando…” en pago/cierre | mobile-coder (admin) |
| V11 | Tras terminada no se puede cambiar técnico | Bloqueo explícito 409 + fila no clicable en TERMINADA+ | API + app |

## Ronda 3 (28/11, prueba cliente/admin)

| ID | Punto | Solución |
|----|-------|----------|
| W1 | Cliente: label “Agregar Tecnico” en perfil | `perfil_agregar_vehiculo` → “Agregar vehículo” |
| W2 | Cliente: volver del detalle de cita deja Mis citas vacía | Repintar adapter con la lista en memoria al recrear vista (flags/carga) |
| W3 | Cliente: sin filtro por estado de cita | Chips Todas/Programada/Confirmada/Convertida/Cancelada, selección única |
| W4 | Cliente: citas y órdenes por recientes | Citas ya DESC; órdenes fecha DESC + número DESC |
| W5 | Cliente: tracking sin imágenes | Sección “Evidencias del servicio” con adjuntos de la OT + captions + visor |
| W6 | Admin: mal UX del formulario de cancelar | `CancelarOtSheet` (bottom sheet, warning, motivo, CTA destructivo con loading) |


