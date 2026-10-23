# Plan Pits360 — Construcción completa app Android

> Estado: `EN EJECUCIÓN`
> Inicio: 2026-09-27
> Orquestación: subagent-driven-development + Reflection Loop

## Restricciones fijas

| Ítem | Decisión |
|---|---|
| Lenguaje | Java (no Kotlin) |
| UI | XML Views + Material 3 |
| Package | `com.dramos.pits360` |
| compileSdk / minSdk | 36.1 / 24 |
| Navegación | Single Activity + Navigation Component |
| Datos | Mock primero (Repository + fake delay) |
| Blueprint | `DAM235-PITS360` solo lectura |
| Estilo | ponytail SIEMPRE, matt-poco para UI |
| MCP | Figma para validación, mobile-next para testing |

## Fases

### F0 — Fundamentos

- [x] **F0.1 Tokens**: `colors.xml` (60 light) + `values-night/colors.xml` (22 dark) desde `tokens.json`
- [x] **F0.2 Tema**: `themes.xml` con `Theme.Material3.DayNight.NoActionBar`, 6 `TextAppearance.Pits360.*`
- [x] **F0.3 Dimens**: `dimens.xml` (topbar 48dp, bottomnav 60dp, iconos 12-24dp, texto 10-36sp)
- [x] **F0.4 Fuentes**: 5 pesos Inter en `res/font/` + `inter.xml`
- [x] **F0.5 Iconos**: Material Symbols webfont en `res/font/`
- [x] **F0.6 Drawables**: 7 drawables base (bg_pill, bg_card, bg_button, bg_input, bg_chip, bg_avatar, ic_notification_dot)

### F1 — Arquitectura

- [x] **F1.1 Nav**: `AndroidManifest` single Activity, `NavHostFragment`, `nav_graph.xml`
- [x] **F1.2 Shell**: `MainActivity` refactor → Fragment container + BottomNav dinámico
- [x] **F1.3 BottomNav**: 3 menús XML (cliente 5, técnico 3, admin 5) + `ColorStateList`
- [x] **F1.4 TopAppBar**: Layout reutilizable `pits360_top_app_bar.xml`
- [ ] **F1.5 Mock data**: Interfaces Repository + implementaciones fake
- [ ] **F1.6 DAO stub**: Contratos DAO preparados para Room

### F2 — Auth

- [x] **F2.1 Splash**: Logo animado, auto-nav → Login
- [x] **F2.2 Login**: 2 inputs, CTA, link registro, offline pill
- [x] **F2.3 Registro**: 5 inputs, Dark theme
- [x] **F2.4 Post-auth**: Login mock → navegación a rol

### F3 — Cliente (12 pantallas)

- [ ] **F3.1 Home**: Welcome header, acciones rápidas, próximas citas
- [ ] **F3.2 Garaje**: Lista vehículos (RecyclerView), empty state
- [ ] **F3.3 Detalle vehículo**: Ficha completa, historial servicios
- [x] **F3.4 Añadir vehículo**: Formulario + foto + validación
- [x] **F3.5 Directorio talleres**: Cards con rating, distancia
- [x] **F3.6 Detalle taller**: Info taller, equipo, servicios
- [x] **F3.7 Reserva paso 1**: SelectCard vehículo + servicios
- [x] **F3.8 Reserva paso 2**: Calendario + TimeSlots
- [x] **F3.9 Reserva paso 3**: Resumen confirmación
- [x] **F3.10 Mis órdenes**: Tabs (Todas/Activas/Historial)
- [x] **F3.11 Detalle OT**: Timeline estado, repuestos
- [x] **F3.12 Perfil**: Datos personales, vehículos, preferencias

### F4 — Técnico (3 pantallas)

- [x] **F4.1 Órdenes**: Lista asignadas, filtro estados
- [x] **F4.2 Detalle OT**: Info cliente/vehículo, checklist
- [x] **F4.3 Perfil**: Stats, certificaciones

### F5 — Admin (7 pantallas)

- [x] **F5.1 Dashboard**: KPIs (4 cards), próximas citas
- [x] **F5.2 Solicitudes**: Lista citas, aprobar/rechazar
- [x] **F5.3 Órdenes**: Lista todas, filtro, buscar
- [x] **F5.4 Detalle OT**: Ficha completa, asignar técnico
- [x] **F5.5 Pago sheet**: BottomSheet overlay, métodos pago
- [x] **F5.6 Catálogo**: Servicios con precio/duración
- [x] **F5.7 Configuración**: Preferencias taller, equipo

### F6 — Cierre

- [x] **F6.1 Room**: Entidades + DAOs reales
- [x] **F6.2 REST**: Retrofit + OkHttp + JWT interceptor
- [x] **F6.3 Sync**: WorkManager, sincronización bidireccional
- [ ] **F6.4 Video**: Grabación demo ≤5 min — PENDIENTE USER
- [x] **F6.5 ZIP**: Release build + ZIP + PDF

## Orden de olas

```
Ola 0: F0 (Fundamentos)
Ola 1: F1.1-F1.4 + F2 (Nav + Shell + Auth)
Ola 2: F1.5-F1.6 (Mock + DAO)
Ola 3: F3.1-F3.4 (Cliente basics)
Ola 4: F3.5-F3.9 (Cliente talleres + reserva)
Ola 5: F3.10-F3.12 (Cliente órdenes + perfil)
Ola 6: F4 (Técnico)
Ola 7: F5.1-F5.4 (Admin core)
Ola 8: F5.5-F5.7 (Admin extras)
Ola 9: F6.1-F6.3 (Cierre datos)
Ola 10: F6.4-F6.5 (Entrega)
```

## Decisiones pendientes (resolver en ejecución)

1. Back icon en TopAppBar — hipótesis, confirmar
2. Técnico tab "Taller" — sin destino, decidir
3. D5 overlay — pantalla subyacente + scrim
4. Gradientes — 4 nodos sin stops, color plano temporal
5. Dark mode — solo A2 validado
