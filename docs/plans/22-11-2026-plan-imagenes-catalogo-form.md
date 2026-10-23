# Plan: Imágenes optimizadas + caché + badge + catálogo marcas/modelos + año picker + validación placa
- Fecha: 22-11-2026 · Tamaño: L · Stack: Android (Java/XML, Coil) + Spring Boot (Cloudinary) · Sin spec previa
- Estado global: ✅ Completado (19/19) · Agentes usados: 8/10 · Modelo: opencode-go/deepseek-v4.1-flash

## Hallazgos de partida (auditoría 21-11 + reporte usuario 22-11)
- Imágenes lentas: `adjunto.url` en BD es la URL ORIGINAL de Cloudinary (tamaños reales: 129 KB–2.4 MB); la app no añade transformaciones de entrega.
- Caché: lista (Garaje) y detalle probablemente construyen URLs distintas → Coil no reutiliza caché entre pantallas.
- Badge blanco vacío sobre la foto en `item_vehiculo` (screenshot usuario: pill blanca sin texto).
- Catálogo marcas/modelos: no existe; `et_modelo`/`et_anio` son AutoComplete con datos mínimos.
- Placa sin validación de formato SV (`^[A-Z]\d{3}-\d{3}$`; datos actuales: P123-456, C987-321).
- Año: campo texto/autocomplete → debe ser selector de año.

## Tablero (DAG)
| ID | Tarea | Agente | Deps | Estado |
|---|---|---|---|---|
| B0 | Recon: item_vehiculo badge, ImagenRemota/URL builder, detalle, AnadirVehiculo, CloudinaryService | repo-reader | - | en_curso |
| B1 | API: transformación de entrada en upload (max 1600px, q_auto, f_auto) + url optimizada en respuestas de adjuntos | backend-coder | B0 | pendiente |
| B2 | App: URL builder canónico con transformaciones (lista w_400, detalle w_1080) + caché Coil compartida | mobile-coder | B0 | pendiente |
| B3 | App: fix badge blanco vacío en item_vehiculo | mobile-coder | B0 | pendiente |
| B4 | App: catálogo marcas→modelos populares SV (offline) para et_modelo/et_marca | mobile-coder | B0 | pendiente |
| B5 | App: selector de año (picker) en et_anio | mobile-coder | B0 | pendiente |
| B6 | App: validación placa SV `^[A-Z]\d{3}-\d{3}$` (auto-uppercase + error) | mobile-coder | B0 | pendiente |
| B7 | Validación: mvnw test + gradlew assembleDebug/test + smoke rápido emulador (imagen caché lista→detalle, badge, form) | validator + orquestador | B1-B6 | pendiente |
| B8 | API: persistir `combustible` (enum opcional GASOLINA/DIESEL/ELECTRICO/HIBRIDO) + `vin` (opcional, 17 alfanum) en Vehiculo (entity/DTOs/validación/tests) | backend-coder | B0 | hecho | ses_dfc4d6469ffebVsqKhZcnvY8C7 · 220/220 · Cloudinary ya optimizaba (B1 confirmado) |
| B9 | App: persistir combustible (form ya lo captura) + campo VIN nuevo opcional + mostrar reales en detalle con fallback "No registrado" + Room entity/migración bump + sync mappings + chips conectados al guardar | mobile-coder | B0 | hecho | ses_dfc4d6464ffewWEPg957hXfvV9 · 40/40 |
| B10 | App: contador "Historial OT" dinámico (hoy "4" hardcodeado) usando OrdenRepository ya inyectado; ocultar si 0 | mobile-coder | B0 | hecho | count real + OrdenDao offline |
| B11 | App: chip "~500 km" ilegible en dark (card MANTENIMIENTO PRÓXIMO del detalle) → tokens day/night correctos | mobile-coder | B0 | hecho | status_warning_accent + text_on_warning |
| B12 | App: horarios del taller offline-first (Room primero, API refresca; nunca ocultar sección por hipo de red) + texto "no disponible sin conexión" | patcher | B0 | hecho | ses_dfc4b71baffeX6w15nqXeGx0dg |
| B13 | App: reserva con mensajes honestos de slots vacíos (día cerrado / sin turnos / sin conexión) | patcher | B0 | en_curso |
| B14 | BD: semana completa de horarios (domingo cerrado `activo=false` para ambos talleres, idempotente) | orquestador | — | hecho |
| B15 | App: "Recordar usuario" real — email+clave guardados CIFRADOS (Keystore/EncryptedSharedPreferences), auto-login al reabrir con JWT expirado, logout explícito sin rebote, mensajes de validación separados | patcher | — | hecho | ses_dfc48b362ffela33DKmOaEeB4v · 40/40 · APK 17MB |
| B16 | App: performance — pintado Room-first en 5 pantallas cliente + red solo si cache viejo (>60s) o sin datos | mobile-coder | B15 | hecho | ronda 2: marcas de frescura por intento + pull de sync marca ts · 49/49 |
| B17 | App: dedupe de requests in-flight (fin de llamadas 2×/3× al mismo endpoint) | mobile-coder | B15 | hecho | AdjuntoUrlCache negativo "sin foto" → 1 GET por vehicleId/proceso |
| B13 | App: reserva con mensajes honestos de slots vacíos (día cerrado / sin turnos / sin conexión) | patcher | B12 | hecho | ses_dfc4b71baffeX6w15nqXeGx0dg · +B13-bis falso negativo cache vacía |
| C3 | App: quemados restantes del detalle — motor/combustible inventado ("2.8 TDI...") → combustible real o "No registrado"; fila "Transmisión" fuera (sin modelo); "Último registro Hoy 08:30" → fecha real de última OT u oculto | patcher | — | hecho | ses_dfc22d156ffe4sz5id46K5QEP4 · verificado en dispositivo |
| B18 | App: validación placa VMT/SERTRACEN oficial `^(AB|MB|RE|CD|CC|MI|CR|PR|P|M|C|A|N|O|D|V|R)([0-9]{1,6}|[0-9][0-9A-F]{3})-2011$` (maxLen 13, mayúsculas, sin auto-guion viejo) | patcher | — | en_curso |
| B19 | App: marca/modelo como combos visibles (dropdown_menu + showDropDown, lista completa, modelo filtrado por marca) | patcher | — | en_curso |
| B20 | App: fix franja gris con teclado (IME insets + adjustResize + scroll bottom padding en form; S24 real, verificable por dump/screenshot) | patcher | B18/B19 | en_curso |
| B21 | App (diseño emil-design-eng vía ui-designer): styling de combos marca/modelo/año (popup M3: radio, surface, borde, ítems 52dp, seleccionado con check/tinte, ripple, dark/light tokens) + pulido del form | ui-designer | B18/B19 | hecho | ses_df4ec193bffefYeMRiwXNkySlg · contraste AA/AAA calculado |
| B22 | App: detalle taller — horarios 12h AM/PM sin segundos + fila teléfono con Llamar (ACTION_DIAL) + cablear btnWaze (waze:// con lat/lng, fallback web) + verificar guardar teléfono en admin | patcher | — | en_curso |
| B23 | BD: teléfonos random en talleres (2440-7853 / 2394-6621) | orquestador | — | hecho |
| B24 | App: reserva — eliminar selector fecha duplicado del paso 1 (fuente única = paso 2), calendario sin fechas pasadas (+tests helper), checkbox política Material M3 con fila clickable | patcher | — | en_curso |
| B25 | App: edición inline del detalle — combos marca/modelo/año (helpers compartidos con alta: DropdownCatalogo + ValidacionPlaca), placa validada, preservar combustible/VIN en el PUT | patcher | — | hecho | 56/56 |
| B26 | App: listado REAL de citas cliente (`MisCitasFragment` + nav) — hoy "Ver todas"/post-reserva/tab Citas abren Mis Órdenes (no hay pantalla de citas); + invalidar frescura al crear cita | patcher | — | hecho | 57/57 · VERIFICADO EN S24: "Mis citas" muestra 24 nov 9:30 AM y 11:00 AM |
| B27 | App: purga de fantasmas en catálogos — talleres/servicios replace-all en pull + horarios por taller (deleteByTaller); la Room del S24 tenía 10 talleres fantasma con telefono='N/D' | patcher | — | hecho | 59/59 |
| B28 | Admin funcional: Solicitudes cache-first + loading/refresh tras aprobar/convertir (invalidar ts) + técnicos filtrados por taller (endpoint tallerId) + cards dashboard sin recorte + timeline `DD/MM/YYYY · HH:MM` | mobile-coder | — | hecho | 61/61 · ses_df4c11bbbffef3xCVElkND5Imn |
| B29 | Admin diseño (emil vía ui-designer): Detalle OT admin + selector de técnico bottom sheet + KPI cards pulidas | ui-designer (⚠️ pasar a modelo `opencode-go/gpt-5.6-luna`, preferencia del usuario) | B28 | en_curso | ses_df4bc8ad2ffeujXcnr07te7Afi |
| B30 | Admin diseño v3 con `opencode-go/gpt-5.6-luna`: pulido/revisión final de los 3 layouts (detalle OT, selector técnico, KPI cards) + integrar el bottom sheet (spec de B29) + **rediseño del form de NUEVO SERVICIO** (`fragment_servicio_form.xml`, "es bien fea") | ui-designer (LUNA) + patcher | B29 | en_curso | ses_df4b0b779ffedbR2XJv8OT59b4 |
| B31 | Admin wiring: BottomSheetDialogFragment de técnicos (spec B29) + `pb_avance` + listener `row_tecnico` + verificación ids del form servicio | patcher | B30 | hecho | 61/61 · verificado en emulador: sheet 200 con tallerId, refresh inmediato al asignar, timeline DD/MM/YYYY · HH:MM |
| B33 | App: fugas scoping admin — órdenes replace-all + filtro cache por taller (ORD-0002 de aaa2 visible) + selector de taller del form servicio lista ambos talleres | patcher | — | hecho | 65/65 · VERIFICADO EN EMULADOR: ORD-0002 fuera, selector solo AutoCentro |
| B32 | API: scoping admin por taller — admin con tallerId solo ve/gestiona su taller (citas, órdenes, usuarios, talleres, acciones); tallerId null = global; tests de scoping | backend-coder | — | hecho | 237/237 · ses_df4b32ef1ffeuiFG29LBJ5CsAJ · admin@pits360 → aaa1 |
| B34 | App (LUNA diseño): sistema de loading (skeleton row/card, inline, empty) + pantalla detalle de cita cliente + fix radio card cita (acento) | ui-designer | — | hecho | spec docs/superpowers/specs/2026-11-23-cita-loading-ui.md · ses_df481dc75ffemWFmvpgy4qIP31 |
| B36 | App: chips de Solicitudes con estado seleccionado visible (activo naranja / inactivo muted) | patcher | — | hecho | 65/65 |
| B35 | App: wiring masivo de loading en todos los fetch + detalle de cita (click desde Mis Citas) + botones Agendar muertos (Garaje/detalle/Home) + sheet de taller | mobile-coder | B34,B37 | hecho | 68/68 · VERIFICADO EN EMULADOR: CitaDetalle, Home/Garaje Agendar, sheet talleres scoped, categorías combo · ses_df47395e1ffe45YFv7KDmlC7vg |
| B37 | App (LUNA): buscador del Catálogo igual al de Órdenes + bottom sheet selector de taller + categoría combo style | ui-designer | — | hecho |
| B38 | App: catálogo fijo de categorías de servicio (combo) + foto→JPEG optimizado (HEIC/timeout) + verificar update servicio | mobile-coder | — | hecho | 68/68 · causa update = `descripcion` @NotBlank |
| B39 | API: aceptar image/heic + image/heif (adjuntos, servicios, talleres) + tests | backend-coder | — | hecho | 242/242 |
| B40 | App (LUNA): rediseño form crear/editar taller con campos sensatos (identidad/contacto/ubicación/detalles/foto/estado) | ui-designer | — | hecho |
| B41 | App: admin scoped no puede crear/editar otras sucursales (ocultar nuevo taller; snackbar claro) + refresco tras guardar taller + confirmar técnicos scoped | patcher | — | hecho | 68/68 |
| B42 | BD/UX nota: taller "Lon Dres" creado queda en BD; gestionable solo por admin global (taller_id null) | orquestador | — | hecho |
| B43 | App (LUNA): config — selectores como bottom sheet genérico + form técnico rediseñado + editor horarios (7 filas TimePicker) + hub pulido | ui-designer | — | hecho | spec docs/superpowers/specs/2026-11-23-b43-configuracion-ui.md |
| B44 | App: wiring de ListaSelectSheet en Configuración + et_taller combo (global scoped) + editor horarios funcional | patcher | B43 | hecho | 68/68 · VERIFICADO EMULADOR: sheets talleres/técnicos, form técnico con et_taller, editor 7 días |
| B45 | BD: admin global de pruebas `admin.global@pits360.com` (pass Usuario2026$, taller_id null) para crear sucursales | orquestador | — | hecho |

## Decisiones
- URL optimizada se DERIVA en la app con helper único (aplica a imágenes YA existentes sin migración) Y la API aplica transformación de ENTRADA para uploads nuevos (archivos reales más livianos en Cloudinary).
- Catálogo de marcas/modelos VA EN LA APP (offline, YAGNI: no requiere API). Marcas populares SV + modelos por marca.
- Placa: regex SV particular; no bloquea datos viejos ya guardados (solo valida al crear/editar).
- Año: picker de años (actual→1990), sin dependencias nuevas.
- **Combustible**: el form YA lo captura pero nunca se persistió (API sin campo, `DetalleVehiculoFragment` quema valor). Se persiste real; OPCIONAL (nulos viejos → detalle "No registrado").
- **VIN**: no existe en el modelo; el detalle muestra un VIN inventado (`"VIN-"+placa+"-"+id`, `DetalleVehiculoFragment.java:130-136`). Se agrega campo opcional al form (validación suave ISO 17 alfanum si se llena), se persiste en API+Room, detalle muestra real o "No registrado".
- Room: bump de versión + migración `ALTER TABLE vehiculos ADD COLUMN combustible/vin` (nullable) + test de migración existente actualizado.

## Verificación final
- [ ] build+tests API y App verdes · [ ] smoke imágenes/badge/form · [ ] reporte

## Registro (log)
- 22-11-2026 · plan creado; recon B0 en curso
- **Preferencia de modelos (usuario, 23-11-2026): `ui-designer` corre SIEMPRE con `opencode-go/gpt-5.6-luna`. Resto de subagentes: `opencode-go/deepseek-v4.1-flash`.**
- 22-11-2026 · API 220/220 (combustible+VIN) · App B2-B6/B9-B11 40/40 · horarios offline-first (B12) · remember-me cifrado (B15) 40/40
- 22-11-2026 · medición perf en dispositivo real (S24): 11-12 GETs por ciclo de tabs, duplicados 2×/3× — causa: fragments re-fetch + sin dedupe
- 22-11-2026 · perf B16/B17 ronda 1 (gates 60s + PeticionUnica) → aún 5 GETs/gate frío por marcas ts nunca escritas (sync path) y adjuntos sin foto no cacheados → ronda 2: marca por intento + SyncRepository marca ts + AdjuntoUrlCache con negativo "sin foto" → **49/49**
- 22-11-2026 · C3 quemados detalle: motor real/No registrado, Transmisión eliminada, Último registro = fecha real de última OT · 49/49 · verificado en dispositivo
- 22-11-2026 · MEDICIÓN FINAL en emulador (APK final): ronda fría 8 GETs (solo adjuntos negativos, 1 vez por proceso) · **ronda caliente 0 GETs** · C3 verificado (tv_motor_valor=No registrado, sin Transmisión, Último registro=2026-10-10, hist OT=1) · screenshots 11/12
- 22-11-2026 · FIN DE FASE — pendientes solo de usuario (commit, rotar Maps, git rm --cached) y P1/P2 documentados
