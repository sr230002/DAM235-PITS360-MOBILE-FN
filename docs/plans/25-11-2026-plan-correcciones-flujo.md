# Correcciones de flujo, lógica y UI/UX — 25/11/2026

Diagnóstico verificado en código (app + API) y decisiones aprobadas por el usuario.
Alcance: ~25 puntos, 3 roles, API + app + BD Neon. Se entrega por fases, cada fase
verificada en emulador (`Pixel_10_Pro_XL`) y API local.

## Decisiones aprobadas
- **Arquitectura talleres**: Super Admin + jerarquía matriz/sucursal (`talleres.parent_id`).
- **BD Neon**: migración aditiva con respaldo previo (rama Neon), sin borrar datos.
- **Alcance**: todo, por fases.

## Arquitectura recomendada (resumen del ADR)

Modelo **Marca / Tiendas** con dos ejes independientes:
1. **Jerarquía organizativa** (opcional, aditiva): `talleres.parent_id` autorreferente.
   - `parent_id = NULL` → taller matriz (o taller independiente).
   - `parent_id = <matriz>` → sucursal de esa matriz.
   - La operación (citas, órdenes, técnicos, servicios, horarios) sigue siendo **por taller**;
     la jerarquía solo agrupa para reporting y para que un admin de marca vea sus sucursales.
2. **Permisos**
   - `super_admin` (nuevo): ve todo, crea/edita cualquier taller y asigna administradores a cualquier taller.
   - `admin` con `taller_id`: administra **solo** su taller (y sus sucursales si es matriz, en lectura).
   - `admin` con `taller_id = NULL` (legado): se migra a `super_admin`.
   - `tecnico`: solo su `taller_id`.
   - `cliente`: solo sus datos.

Por qué no "un admin por marca": el scoping actual (`AdminScope`) es por `taller_id` y la
operación diaria es por taller. Añadir `parent_id` permite agrupar sin reescribir consultas.
Habilitar administradores de marca completa requeriría un `usuario_talleres` N:M; se deja
fuera de esta ronda y queda documentado como extensión natural (`usuario_taller` con rol).

## Soluciones técnicas por punto

### Técnico
| # | Punto | Solución | Fase |
|---|-------|----------|------|
| T1 | Botón Guardar notas | Mostrar `btn_guardar_nota` y persistir con endpoint nuevo `POST /ordenes/{id}/nota` (no cambia estado) | 2 |
| T2 | Documentar durante EN_PROCESO | Habilitar notas y adjuntos en estados `ASIGNADA` y `EN_PROCESO`, sin límite de veces; API valida estado | 2 |
| T3 | Bloqueo tras Terminada | API rechaza 409 en `nota`/`adjuntos` si estado ∈ `TERMINADA, PAGADA, FINALIZADA, CANCELADA`; UI oculta CTA | 2 |
| T4 | Hamburger en Órdenes/Taller | Usar `Pits360Ui.setupTopBar`; back arrow abre drawer en vez de `finish()` | 2 |
| T5 | Órdenes y Taller duplicados | Eliminar tab "Taller" del bottom nav técnico (queda Órdenes + Perfil) | 2 |
| T6 | Back cierra app | Back arrow de top-level abre drawer; back del sistema respeta `popUpTo(start)` | 2 |
| T7 | Perfil técnico editable | Reutilizar patrón de `PerfilClienteFragment` (`PUT /perfil`, foto, contraseña) en `TecnicoPerfilFragment` | 2 |
| T8 | Cerrar sesión consistente | Ítem de drawer + botón en pantalla (mismo texto y posición) para los 3 roles | 2 |
| T9 | Borde de tarjeta cortado | Corregir `bg_card` + clip (`clipToOutline`) en la tarjeta del técnico | 2 |
| T10 | Tracking OT | Nuevo `Timeline` con línea, nodos por estado, fecha/hora y notas (cliente y técnico) | 3 |

### Admin
| # | Punto | Solución | Fase |
|---|-------|----------|------|
| A1 | Crear técnicos | Ya existe; se mantiene y se le añade asignación de rol admin para Super Admin | 2 |
| A2 | Crear sucursales | `POST /talleres` restringido a `super_admin`; formulario con selector "matriz" (`parent_id`) | 1-2 |
| A3 | Jerarquía/Super Admin | Migración `parent_id` + rol `super_admin` + mapeo en app | 1 |
| A4 | 409 al re-aprobar | Ocultar Aprobar/Rechazar cuando estado ≠ `PROGRAMADA` | 1 |
| A5 | Convertir exige técnico | `POST /citas/{id}/convertir` con `tecnicoId` obligatorio; UI abre selector de técnicos del taller | 1 |
| A6 | Aprobar vs Convertir | Texto explicativo bajo el encabezado de solicitud + copy en el selector | 1 |
| A7 | Imágenes catálogo | `ServicioCatalogoAdapter` pinta `fotoUrl` con `ImagenRemota` + transformación `w_400` | 3 |
| A8 | Foto taller en Configuración | Dar id al `ImageView`, cargar `fotoUrl` con transformación y placeholder | 3 |
| A9 | Perfil admin | Nueva pantalla (reusa patrón de perfil) + ítem en drawer + destino en `nav_graph` | 2 |

### Cliente
| # | Punto | Solución | Fase |
|---|-------|----------|------|
| C1 | Agendar elige taller | Selector de taller dentro del paso 1 (sheet con talleres activos); `DetalleVehiculo` solo pasa vehículo | 3 |
| C2 | Unificar órdenes/citas | Un destino "Mi actividad" con dos segmentos (Citas | Órdenes) reutilizando `CitaAdapter` y `OrdenAdapter`; Home entra al segmento Órdenes | 3 |
| C3 | Estado real cita→OT | API añade `estadoOrden` a la respuesta de cita (derivado de `ordenes.cita_id`); `CitaAdapter` lo muestra si existe | 1 |
| C4 | Timeline | Igual que T10, reutilizado en detalle de cita y de OT | 3 |
| C5 | Chips de filtro | Selector `bg_chip_selector` (`state_selected`) + `setSelected` en `DirectorioFragment` | 3 |
| C6 | Descargar ficha | Generar PDF local (`PdfDocument`) con vehículo + historial de servicios y guardarlo en Downloads vía MediaStore | 3 |

## Contratos entre capas (fijos antes de codificar)

1. Rol `super_admin` en `usuarios.rol`; la app lo trata como admin con permiso de creación.
2. `talleres.parent_id uuid NULL REFERENCES talleres(id) ON DELETE SET NULL`.
3. `CitaResponse` añade `estadoOrden` (string nullable) y `ordenId` (string nullable).
4. `POST /citas/{id}/convertir` body `{ "tecnicoId": "<uuid>" }` obligatorio; 400 si falta,
   409 si el técnico no pertenece al taller; la orden nace `ASIGNADA` (avance 10) con evento.
5. `POST /ordenes/{id}/nota` body `{ "texto": "..." }`; 409 si la OT no admite notas.
6. Adjuntos `POST /adjuntos` mantiene contrato; el backend valida estado de la OT.

## Fases
- **Fase 1 (flujo/estado)**: migración BD + roles + convertir con técnico + `estadoOrden` +
  botones de aprobación + notas backend. Verificación API (tests) y app.
- **Fase 2 (técnico/admin)**: notas+fotos UI con Guardar y bloqueo, menú/back, perfiles, logout, tarjeta.
- **Fase 3 (cliente/media/UI)**: selector de taller, Mi actividad unificada, timeline, chips, imágenes, PDF.

## Tablero
| ID | Tarea | Agente | Estado |
|----|-------|--------|--------|
| F1-DB | Respaldo (rama) + migración `parent_id` + `super_admin` | orquestador | hecho (rama `br-still-smoke-b4fzm4ji`) |
| F1-API | Roles, scoping creación, convertir+técnico, `estadoOrden`, endpoint nota, tests | backend-coder | en_curso (ses_dea247d72ffe75Smmy9oe9Lf6t) |
| F1-APP | Botones aprobación, explicación, convertir con selector, estado real en Mis citas | mobile-coder | en_curso (ses_dea247d6bffe1c07vlxtvQpgHN) |
| F2 | Técnico (notas/fotos/nav/perfil) + admin perfil | mobile-coder x2 | hecho (verificado en emulador) |
| F3 | Cliente (taller, mi actividad, timeline, chips, imágenes, PDF) | mobile-coder x3 | hecho (verificado en emulador) |
| F3b | Timeline: evitar títulos duplicados en eventos de nota | patcher | en_curso (ses_de9b4c41effeE5YUR4g9U3IS1o) |
| REV | Revisión final fases 1-3 | reviewer | hecho — CAMBIOS REQUERIDOS (13 hallazgos) |
| FIX1 | API: scoping técnico/usuarios/adjuntos, numeración OT, nota acumulativa + tests | backend-coder | en_curso (ses_de9b0b7e4ffeAUYt3oeCbDMhqZ) |
| FIX2 | App: skeletons por segmento, avatar con timeout, color estado real, resets, executor | mobile-coder | en_curso (ses_de9b0b7dcffet6u8mFL5Fuh4vh) |
| FIX3 | Re-review acotada + cierre | reviewer | hecho — 6 hallazgos (1 regresión media de scope, resto low) |
| FIX4 | API: scope clientes (taller null) + shortcut lock; App: avatar downscale, carga de citas | backend-coder + mobile-coder | hecho — API 266 tests, app build+test verdes |
| CIERRE | App instalada y abierta en emulador; API corriendo | orquestador | hecho |
| VERIF | Verificación por fase en emulador + API | orquestador | F1 hecho |
