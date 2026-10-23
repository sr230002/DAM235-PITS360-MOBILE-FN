# Anexo C — Auditoría UI vs kit Figma (PITS-360)

Fuente de verdad: Figma `HYMupy7hlcP7WaDsN6a6zP`, página `0:1` "Design System & UI Kit" (solo componentes/tokens, sin pantallas). App: `com.dramos.pits360`, recursos en `app/src/main/res`. Sin edición de código en este ítem.

## 0. Método y evidencia
- Variables reales vía `get_variable_defs` por componente (31 tokens de color + 5 `Pits360/*` tipográficos).
- Geometría exacta vía `get_design_context` (React+Tailwind de referencia) para Button/*, Badge, Chip, Input, Card/*, TopAppBar, BottomNav, Logo, OrderTicket.
- Capturas descargadas en `C:\Users\david\AppData\Local\Temp\opencode\shots\` (8 PNG, maxDimension 512): `btn-primary`, `badge-recibido`, `input-correo`, `card-base`, `topappbar-home`, `bottomnav-garaje`, `order-ticket`, `logo`.
- Comparación con `colors.xml`, `values-night/colors.xml`, `dimens.xml`, `themes.xml`, drawables y layouts. No se leyeron los 30 layouts completos; solo los citados.

## 1. Tokens

### 1.1 Color (Figma variable → Android)

| Token Figma | Recurso Android | Valor Figma | Valor app | ¿Existe? | ¿Coincide? | Acción |
|---|---|---|---|---|---|---|
| `--color-text-on-action` | `@color/text_on_action` | `#FFFFFF` | `#FFFFFF` | sí | sí | ninguna |
| `--color-action-primary` | `@color/action_primary` | `#F97316` | `#F97316` | sí | sí | ninguna |
| `--color-text-primary` | `@color/text_primary` | `#0F172A` | `#0F172A` | sí | sí | ninguna |
| `--color-bg-surface` | `@color/bg_surface` | `#F8FAFC` | `#F8FAFC` | sí | sí | ninguna |
| `--color-text-strong` | `@color/text_strong` | `#1F2937` | `#1F2937` | sí | sí | ninguna |
| `--color-action-subtle` | `@color/action_subtle` | `#FFF7ED` | `#FFF7ED` | sí | sí | ninguna |
| `--color-status-info` | `@color/status_info` | `#2563EB` | `#2563EB` | sí | sí | ninguna |
| `--color-status-info-bg` | `@color/status_info_bg` | `#EFF6FF` | `#EFF6FF` | sí | sí | ninguna |
| `--color-status-info-accent` | `@color/status_info_accent` | `#BFDBFE` | `#BFDBFE` | sí | sí | ninguna |
| `--color-status-success` | `@color/status_success` | `#16A34A` | `#16A34A` | sí | sí | ninguna |
| `--color-text-success` | `@color/text_success` | `#047857` | `#047857` | sí | sí | ninguna |
| `--color-status-success-bg` | `@color/status_success_bg` | `#F0FDF4` | `#F0FDF4` | sí | sí | ninguna |
| `--color-status-success-accent` | `@color/status_success_accent` | `#A7F3D0` | `#A7F3D0` | sí | sí | ninguna |
| `--color-text-muted` | `@color/text_muted` | `#64748B` | `#64748B` | sí | sí | ninguna |
| `--color-bg-app` | `@color/bg_app` | `#FFFFFF` | `#FFFFFF` | sí | sí | ninguna |
| `--color-border-default` | `@color/border_default` | `#E2E8F0` | `#E2E8F0` | sí | sí | ninguna |
| `--color-status-warning` | `@color/status_warning` | `#F59E0B` | `#F59E0B` | sí | sí | ninguna |
| `--color-status-warning-bg` | `@color/status_warning_bg` | `#FFFBEB` | `#FFFBEB` | sí | sí | ninguna |
| `--color-status-warning-soft` | `@color/status_warning_soft` | `#FDE68A` | `#FDE68A` | sí | sí | ninguna |
| `--color-status-danger` | `@color/status_danger` | `#DC2626` | `#DC2626` | sí | sí | ninguna |
| `--color-status-danger-bg` | `@color/status_danger_bg` | `#FEF2F2` | `#FEF2F2` | sí | sí | ninguna |
| `--color-border-danger-badge` | `@color/border_danger_badge` | `#FCA5A5` | `#FCA5A5` | sí | sí | ninguna |
| `--color-text-placeholder` | `@color/text_placeholder` | `#94A3B8` | `#94A3B8` | sí | sí | ninguna |
| `--color-icon-default` | `@color/icon_default` | `#1C1B1F` | `#1C1B1F` | sí | sí | ninguna |
| `--color-text-nav-muted` | `@color/text_nav_muted` | `#333D55` | `#333D55` | sí | sí | ninguna |
| `--color-text-label` | `@color/text_label` | `#334155` | `#334155` | sí | sí | ninguna |
| `--color-text-action-strong` | `@color/text_action_strong` | `#C2410C` | `#C2410C` | sí | sí | ninguna |
| `--color-status-success-emerald` | `@color/status_success_emerald` | `#10B981` | `#10B981` | sí | sí | ninguna |
| `--color-status-warning-accent` | `@color/status_warning_accent` | `#FBBF24` | `#FBBF24` | sí | sí | ninguna |
| `--color-text-muted-strong` | `@color/text_muted_strong` | `#475569` | `#475569` | sí | sí | ninguna |

Conclusión color: los 30 tokens usados en el kit existen con valor idéntico. La app además define tokens extra no presentes en el kit (`bg_strong`, `bg_subtle`, `text_secondary`, `text_footer`, `text_action_subtle`, `text_warning*`, `action_pressed`, `action_accent`, `status_info_accent_strong`, etc.) — P2, limpiar solo si quedan sin uso. `values-night/colors.xml` sobrescribe 22 tokens; el kit no provee dark, por lo que la paridad dark queda sin referencia (verificar contraste manual) — P2.

### 1.2 Tipografía

| Figma | Android | Figma | App | ¿Coincide? | Acción |
|---|---|---|---|---|---|
| `Pits360/Display` | `TextAppearance.Pits360.Display` | 36sp / 800 | 36sp / 800 | sí | ninguna |
| `Pits360/Title` | `TextAppearance.Pits360.Title` | 16sp / 700 / lh 20 | 16sp / 700 | sí (size/weight) | añadir `android:lineHeight="20sp"` (P2) |
| `Pits360/Title-Small` | `TextAppearance.Pits360.TitleSmall` | 14sp / 700 / lh 18 | 14sp / 700 | sí | añadir `lineHeight="18sp"` (P2) |
| `Pits360/Body` | `TextAppearance.Pits360.Body` | 14sp / 400 / lh 20 | 14sp / 400 | sí | añadir `lineHeight="20sp"` (P2) |
| `Pits360/Label` | `TextAppearance.Pits360.Label` | 12sp / 700 / lh 16 | 12sp / 700 | sí | añadir `lineHeight="16sp"` (P2) |
| `Pits360/Caption` | `TextAppearance.Pits360.Caption` | 10sp / 500 / lh 14 | 10sp / 500 | sí | añadir `lineHeight="14sp"` (P2) |

### 1.3 Dimens

| Token app | Figma | ¿Coincide? | Acción |
|---|---|---|---|
| `pits360_design_width` 390dp | ancho de diseño 390 | sí | ninguna |
| `pits360_design_width_wide` 412dp | variante ancha | sí | ninguna |
| `pits360_top_app_bar_height` 48dp | TopAppBar 48 | sí | ninguna |
| `pits360_bottom_nav_height` 72dp | BottomNav 60 | no | cambiar a 60dp o documentar safe-area (P1) |
| `pits360_bottom_nav_cell_height` 58dp | celda 58 | sí | ninguna |
| `pits360_icon_12..24` | slots 12-24 | sí | ninguna |
| `pits360_text_*` | 10-36sp | sí | ninguna |

## 2. Componentes (kit → app)

| Componente kit (nodo) | Estado en app (file:line) | Diferencia concreta | Corrección mínima | Prioridad |
|---|---|---|---|---|
| `Button/Primary` (9:7) | `fragment_home.xml:189` (MaterialButton) y `drawable/bg_button_primary.xml:6` | radio 12 (drawable) vs 8; alto 37 vs 40; sombra kit `0 1 2 /0.08` ausente; texto 16 vs 12 en variante con icono | radio 8, alto 40, padding 12, `elevation="1dp"`, texto `TextAppearance.Pits360.Label` en variante icono | P1 |
| `Button/Secondary` (9:8) | `item_orden.xml:334` (`Widget.Material3.Button.OutlinedButton`), `drawable/bg_button_secondary.xml:4` | radio 12 vs 8; borde `border_default` vs `text_strong`; alto 40 vs 34 | radio 8, stroke `text_strong` 1dp, alto 34 | P1 |
| `Button/Tonal` (9:9) | sin drawable propio; reusa `bg_button_secondary` en `fragment_configuracion.xml:122` | no existe tonal dedicado; radio 12 vs 8 | crear `bg_button_tonal` radius 8, bg `action_subtle`, borde `action_subtle`, texto `action_primary` 14 | P2 |
| `Button/Red` (238:2630) | botones "Cerrar sesión" en perfil (grep `bg_button_secondary`) | radio 12 vs 8; alto variable | radio 8, alto 25, bg `status_danger`, icono 18 | P2 |
| `FAB/Extended` (9:10) | altas en admin (grep `bg_button_primary`) | radio 8 ok; sombra `0 2 4 /0.15` ausente | elevation 2dp, alto 29, texto 14+16 | P2 |
| `Badge/Status/*` (7:67/71/75/79/83/87) | `fragment_home.xml:510` y similares | app usa `bg_pill` + tint, radio 12 ok; verificar borde `status_info_accent` en info y texto 12 medium | mantener radio 12, gap 6, punto 8, texto medium 12 con color de estado | P1 |
| `Chip/FilterChip` (7:96) | filtros en admin (`fragment_ordenes_admin.xml`), `drawable/bg_filtro.xml:5`, `bg_filtro_chip_on.xml:6` | radio 14 vs 16; inactivo borde `border_default` vs `text_strong` | radio 16; inactivo stroke `text_strong` 1dp; padding 12/8 | P1 |
| `Input/Correo` (7:102) | `fragment_login.xml` (TextInputLayout), `drawable/bg_input.xml:4` | radio 12 vs 8; stroke `border_input` vs `border_default` | radio 8, stroke `border_default`, alto 44, placeholder 14 `text_muted` | P1 |
| `Card/Base` (7:196) | todos los cards vía `drawable/bg_card.xml` | radio 16 y borde ok; sombra `0 1 2 /0.05` ausente | añadir `android:elevation="1dp"` o shadow en drawable | P2 |
| `TopAppBar/Home` (104:3022) | `fragment_home.xml:10`, `pits360_top_app_bar.xml` | título `TextAppearance.Pits360.Title` (16) vs kit 14 `text_strong` tracking 1px; borde inferior ausente | `titleTextAppearance=TitleSmall`, `letterSpacing="0.07"`, stroke bottom 1dp `border_default` | P1 |
| `BottomNav` (104:3129) | menús `bottom_nav_*.xml`, `values/dimens.xml:9` | alto 72 vs 60; sombra `0 -2 8 /0.08` ausente; activo radio 14 por verificar | alto 60, elevation 2dp con shadow, pill activo radius 14 | P1 |
| `Logo` (7:161) | `pits360_logo_hallo.xml`, splash | cuadrado 64 radius 16 bg `action_primary` y badge 20 radius 10 coinciden | ninguna (verificar glifo/badge en splash) | P2 |
| `Card/OrderTicket` (165:184) | `item_orden.xml:11` | `bg_card` radius 16 vs kit 12; sombra `0 1 2 /0.04` ausente; padding 14 vs 16 | crear `bg_card_order` radius 12 o cambiar radius a 12 + elevation 1dp | P1 |
| `Card/OrderClient` (170:156) | `item_orden.xml` (cliente) | igual que OrderTicket | mismo | P1 |
| `Card/OrderAdmin` (181:183) | `item_orden_admin.xml` | radius 16 vs 12 | radius 12 | P1 |
| `ListItem/Vehicle` (174:89) | `item_vehiculo.xml:8` | usa `bg_card` radius 16; kit card base radius 16 → coincide | ninguna | — |
| `Card/Taller` (209:2098) | `item_taller.xml` | verificar radius/shadow contra kit | usar radius 12 + elevation 1dp (P2) | P2 |
| `Card/ServiceCatalog` (187:85) | `item_servicio_catalogo.xml` | verificar | radius 12 (P2) | P2 |
| `Card/KpiAdmin` (176:72) | dashboard admin | verificar | radius 12 (P2) | P2 |
| `TimeSlot` (160:680) | `item_horario.xml` | verificar estados available/selected/full | mapear colores kit (P2) | P2 |
| `Pasos` (237:2243) | reserva paso 1-3 | verificar | padding 16, radio 8 (P2) | P2 |
| `Calendario` (237:2424) | `item_celda_calendario.xml` | verificar | radio 8, selección `action_primary` (P2) | P2 |

## 3. Iconos del kit ausentes en la app

El kit define 132 Material Symbols; la app tiene 59 drawables `ic_*`. Faltan 83:

`account_circle, add_a_photo, add_circle, add_comment, alt_route, assignment_turned_in, build_circle, calendar_today, call, car_repair, category, chat, checklist, close, cloud_off, commute, construction, contact_support, dashboard, delete, description, distance, edit_calendar, edit_note, engineering, event, event_available, event_upcoming, fact_check, filter_alt, filter_list, garage, garage_door, help, help_outline, hub, info, inventory_2, key, keyboard_arrow_down, laptop_chromebook, local_fire_department, lock_outline, login, mail, manage_history, menu, mic, minor_crash, more_vert, network_cell, notifications_active, pace, palette, pause, person_add, phone_android, phone_iphone, play_arrow, precision_manufacturing, priority_high, progress_activity, propane, radio_button_checked, radio_button_unchecked, receipt_long, security, share, stars, store, storefront, swap_vert, task_alt, terminal, timer, tire_repair, trending_up, unfold_more, unfold_more_double, verified_user, visibility, water_drop, zoom_in`

Dónde harían falta (P1 salvo indicación):
- TopAppBar global: `menu`, `more_vert`, `notifications_active` (todas las pantallas con topbar) — P1.
- Badges/listas: `verified`, `local_fire_department`, `priority_high`, `checklist`, `task_alt` (badges de estado y OT) — P2.
- Formularios: `mail`, `lock_outline`, `phone_android`, `photo_camera` (login/registro/añadir vehículo) — P2.
- Navegación/admin: `dashboard`, `filter_list`, `tune`, `settings` (dashboard admin) — P2.
- El resto se usa al replicar componentes del kit (chips, list items, select cards) — P2.

## 4. Motion / feedback (emilkowalski-design)

| Pantalla/componente | Problema | Corrección mínima | Prioridad |
|---|---|---|---|
| Botones (`bg_button_primary/secondary`) | solo cambio de color en pressed; sin `scale(0.97)` | añadir `android:state_pressed` con `scaleX/scaleY=0.97` o ripple+scale en drawable | P1 |
| `fragment_pago_sheet.xml` (bottom sheet) | sin animación de entrada/salida | slide-up 250ms ease-out + fade backdrop 200ms | P1 |
| RecyclerViews de listados | sin item animator; cambios bruscos | `DefaultItemAnimator` + fade 150ms en items nuevos | P2 |
| Home (`fragment_home.xml`) accesos rápidos | todos aparecen a la vez | stagger 50ms en los 4 cards (decorativo) | P2 |
| Estados vacíos | no existen vistas empty en layouts | añadir empty state con icono + texto (P2) | P2 |
| Splash (`fragment_splash.xml`) | animaciones existentes; sin `prefers-reduced-motion` | respetar reduced motion (opacity solo) | P2 |
| Acciones de teclado (búsqueda) | no animar | sin animación | P0 (no hacer) |

## 5. Punch list por pantalla (nav_graph.xml)

Orden: primero lo más visible (Home, Garaje, Login, listados).

1. **HomeFragment** (`fragment_home.xml`): topbar título 16→14 `text_strong` tracking 1px + borde inferior (P1); botón agendar alto 37→40 y texto 16→12 (P1); accesos rápidos stagger opcional (P2).
2. **GarajeFragment** (`fragment_garaje.xml` + `item_vehiculo.xml`): card radius 16 ok; botones primario/secundario alto 40 y radio 8 (P1); placa chip radius 6 (kit `Chip/Plate`) vs app 8? mantener 6 (P2).
3. **LoginFragment** (`fragment_login.xml`): input radio 12→8 y stroke `border_input`→`border_default` (P1); badge/logo coincide; botón primario 40 (P1).
4. **MisOrdenesFragment** (`fragment_mis_ordenes.xml` + `item_orden.xml`): card radius 16→12 (P1); status pill radio 14 ok; placa chip radius 6 (P2).
5. **DetalleOtClienteFragment** (`fragment_detalle_ot_cliente.xml`): topbar variant "Pantalla" con back; card radius 12 (P1); botones radio 8.
6. **DirectorioFragment** (`fragment_directorio.xml` + `item_taller.xml`): card taller radius 12 (P2); filtros radio 16 (P1).
7. **DetalleTallerFragment** (`fragment_detalle_taller.xml`): card base radius 16 ok; botón agendar 40 (P1).
8. **ReservaPaso1Fragment** (`fragment_reserva_paso1.xml`): `Pasos` radius 8 (P2); select cards radio 16? verificar (P2).
9. **ReservaPaso2Fragment** (`fragment_reserva_paso2.xml`): `TimeSlot` estados (P2); input radius 8 (P1).
10. **ReservaPaso3Fragment** (`fragment_reserva_paso3.xml`): confirmación card radius 12 (P1); botón primario 40 (P1).
11. **DetalleVehiculoFragment** (`fragment_detalle_vehiculo.xml`): card base radius 16 ok; botones radio 8 (P1).
12. **AnadirVehiculoFragment** (`fragment_anadir_vehiculo.xml`): inputs radio 8 (P1); upload card radius 16? verificar (P2).
13. **PerfilClienteFragment** (`fragment_perfil_cliente.xml`): botón rojo radius 8 (P2); avatar chip radius 14 (P2).
14. **SplashFragment** (`fragment_splash.xml`): logo coincide; reduced motion (P2).
15. **RegistroFragment** (`fragment_registro.xml`): inputs radio 8 (P1); badge logo coincide.
16. **RoleFragment** (`fragment_role.xml`): cards radius 16 ok; botones radio 8 (P1).
17. **TecnicoOrdenesFragment** (`fragment_tecnico_ordenes.xml` + `item_orden_tecnico.xml`): card radius 12 (P1); filtros radio 16 (P1).
18. **TecnicoDetalleOtFragment** (`fragment_tecnico_detalle_ot.xml`): card radius 12 (P1); botones radio 8 (P1).
19. **TecnicoPerfilFragment** (`fragment_tecnico_perfil.xml`): botón rojo radius 8 (P2).
20. **DashboardAdminFragment** (`fragment_dashboard_admin.xml`): KPI cards radius 12 (P2); topbar título 14 (P1).
21. **SolicitudesFragment** (`fragment_solicitudes.xml` + `item_solicitud.xml`): card radius 12 (P1); filtros radio 16 (P1).
22. **OrdenesAdminFragment** (`fragment_ordenes_admin.xml`): filtros radio 16 (P1); cards radius 12 (P1).
23. **DetalleOtAdminFragment** (`fragment_detalle_ot_admin.xml`): card radius 12 (P1); botones radio 8 (P1).
24. **CatalogoFragment** (`fragment_catalogo.xml` + `item_seccion_catalogo.xml`): chips certificado radius 14 (P2); FAB extended sombra (P2).
25. **ConfiguracionFragment** (`fragment_configuracion.xml`): botones tonales radius 8 (P2); inputs radius 8 (P1).

## 6. Resumen de prioridades
- **P0**: no animar acciones de teclado (ya correcto).
- **P1**: radios de botones/inputs/cards de orden, topbar, bottom nav alto, filtros, badge consistencia.
- **P2**: sombras/elevación, tipografía line-height, tokens extra, dark mode, iconos faltantes, motion decorativo.
