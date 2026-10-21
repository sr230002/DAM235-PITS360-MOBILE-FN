# Pits360 — Flujos completos con datos reales (diseño)

Fecha: 2026-11-02
Repos: `DAM235-PROYECTO` (Android) y `DAM235-PROYECTO-API` (Spring Boot)
Rama: `p3` en ambos. Sin commit ni push por parte de los agentes.

## 1. Intención

La app hoy tiene pantallas y navegación, pero el flujo real está incompleto:
escrituras deshabilitadas, técnicos y totales hardcodeados, horarios fijos en
código, talleres sembrados desde un fake, fotos locales y sin enforcement de
roles. El objetivo es que los tres roles (cliente, técnico, admin) completen el
ciclo real de un taller automotriz contra Neon, con Room como caché local y
sincronización manual/15 min.

## 2. Objetivos

1. El rol del usuario sale de `usuarios.rol` en la base y se aplica en la API y
   en la navegación de la app.
2. El admin crea talleres, técnicos, servicios y horarios desde la app, con
   fotos subidas a Cloudinary.
3. El cliente ve talleres, servicios y horarios disponibles reales, y agenda
   una cita eligiendo un slot libre.
4. El admin recibe la cita, la convierte en orden, asigna un técnico y registra
   el cobro; la orden se cierra y el cliente ve el tracking.
5. El técnico ve solo sus órdenes asignadas, reporta avance y termina el
   trabajo.
6. Todo lo anterior persiste en Neon y en Room. Nada de listas, precios,
   técnicos, horarios ni fotos quemadas.
7. Las imágenes se cargan desde Cloudinary, optimizadas, con skeleton mientras
   cargan y fallback si fallan.

## 3. No objetivos

- Pasarela de pago real. Se deja el modelo listo (`proveedor`, `referencia`,
  `estado`) pero solo se registra efectivo/transferencia.
- Sincronización cada 30 s. Se mantiene el botón manual y WorkManager a 15 min.
- Migrar la app a Kotlin o Compose. Sigue siendo Java + Views.
- Multi-servicio por cita/orden: una cita/orden referencia un solo servicio.
- Multi-taller por admin/propietario: el admin gestiona todos los talleres.

## 4. Restricciones

- Android: Java (no Kotlin), AGP 9.2.1, minSdk 24, Room 2.6.1, Retrofit 2.9.0,
  Navigation 2.7.7. Solo se agrega Coil para imágenes (`io.coil-kt:coil:2.7.0`).
- API: Spring Boot 4.1.1, Java 21, JPA/Hibernate, JWT, Cloudinary SDK.
- Base: Neon `pits360`. Cambios con `ALTER TABLE` aditivos; prohibido borrar
  datos existentes.
- Los agentes no ejecutan commit, push, checkout ni stash.
- Emulador local: AVD `Pixel_10_Pro_XL` (ya existe en el SDK).

## 5. Modelo de datos

### 5.1 Columnas nuevas en tablas existentes

| Tabla | Columna | Tipo | Uso |
|---|---|---|---|
| `usuarios` | `taller_id` | varchar(36) null | Taller del técnico |
| `talleres` | `foto_url` | varchar(512) null | Foto del taller en Cloudinary |
| `talleres` | `descripcion` | text null | Descripción comercial |
| `talleres` | `activo` | boolean not null default true | Ocultar sin borrar |
| `servicios` | `taller_id` | varchar(36) null | Servicio pertenece a un taller |
| `servicios` | `foto_url` | varchar(512) null | Foto del servicio |
| `servicios` | `activo` | boolean not null default true | Ocultar sin borrar |
| `vehiculos` | `usuario_id` | varchar(36) null | Dueño del vehículo |
| `citas` | `usuario_id` | varchar(36) null | Cliente que agenda |
| `citas` | `servicio_id` | varchar(36) null | Servicio reservado |
| `ordenes` | `usuario_id` | varchar(36) null | Cliente de la orden |
| `ordenes` | `servicio_id` | varchar(36) null | Servicio cobrado |

Backfill para datos existentes: `servicios.taller_id = TALLER_1`,
`vehiculos.usuario_id = U_CLIENTE`, `citas.usuario_id = U_CLIENTE`,
`ordenes.usuario_id = U_CLIENTE`, `usuarios.taller_id = TALLER_1` para el
técnico semilla, `talleres.activo = true`, `servicios.activo = true`.

### 5.2 Tablas nuevas

**`horarios_taller`** — configuración de disponibilidad por taller.

| Columna | Tipo | Nota |
|---|---|---|
| `id` | varchar(36) PK | UUID servidor |
| `taller_id` | varchar(36) not null | |
| `dia_semana` | int not null | 1=lunes … 7=domingo |
| `hora_inicio` | time not null | |
| `hora_fin` | time not null | |
| `activo` | boolean not null default true | |
| índice único | (`taller_id`, `dia_semana`, `hora_inicio`) | evita duplicados |

Seed inicial por taller: lunes a viernes `08:00–17:00`, sábado `08:00–12:00`.
Domingo sin fila. El admin puede editar estas filas.

**`pagos`** — cobro simulado, preparado para pasarela.

| Columna | Tipo | Nota |
|---|---|---|
| `id` | varchar(36) PK | |
| `orden_id` | varchar(36) not null | |
| `monto` | double precision not null | |
| `metodo` | varchar(20) not null | `EFECTIVO`, `TRANSFERENCIA` |
| `estado` | varchar(20) not null | `PAGADO` (futuro: `PENDIENTE`, `FALLIDO`) |
| `referencia` | varchar(120) null | Nº de transferencia |
| `proveedor` | varchar(40) null | Futuro gateway |
| `registrado_por` | varchar(36) null | Usuario admin |
| `fecha_pago` | timestamp not null | |

**`orden_eventos`** — historial de tracking.

| Columna | Tipo |
|---|---|
| `id` | varchar(36) PK |
| `orden_id` | varchar(36) not null |
| `estado` | varchar(30) not null |
| `nota` | varchar(500) null |
| `usuario_id` | varchar(36) null |
| `fecha` | timestamp not null |

### 5.3 Estados

- Cita: `PROGRAMADA → CONFIRMADA → CONVERTIDA`; `PROGRAMADA|CONFIRMADA →
  CANCELADA`. Sin estados fuera de ese conjunto.
- Orden: `RECIBIDA → ASIGNADA → EN_PROCESO → TERMINADA → PAGADA →
  FINALIZADA`; `CANCELADA` desde cualquier estado previo a `PAGADA`.
- Toda transición de orden escribe una fila en `orden_eventos` con el usuario
  que la ejecutó.
- No se permite `FINALIZADA` sin un pago en estado `PAGADO`.

### 5.4 Datos legacy

- Normalización al aplicar la migración: `ordenes.estado = 'RECIBIDO'` →
  `RECIBIDA`; `ordenes.estado = 'FINALIZADO'` → `FINALIZADA`.
- Las órdenes que ya estaban `FINALIZADA` antes de este cambio quedan exentas
  de la regla de pago: son históricas y no se les inventa un pago. La regla
  aplica solo a cierres nuevos.
- `citas.servicio_id` puede quedar null en citas viejas. Al convertir, la orden
  nace con `total = 0` y el admin ajusta el monto al cobrar.

## 6. API

### 6.1 Seguridad por rol (cambio de fondo)

- `JwtFilter` deja de crear authorities vacías: busca el usuario por email en
  `usuarios` y publica `ROLE_CLIENTE`, `ROLE_TECNICO` o `ROLE_ADMIN` según
  `rol` en la base. Si el usuario no existe, 401. No se agrega columna
  `activo` a usuarios.
- `@EnableMethodSecurity` + `@PreAuthorize` en los endpoints de escritura.
- Reglas:
  - Talleres, servicios, horarios, técnicos, asignación, pago y cierre: `ADMIN`.
  - Crear cita: `CLIENTE`.
  - Aprobar/rechazar/convertir cita: `ADMIN`.
  - Avance de orden: `TECNICO` asignado o `ADMIN`.
  - Lectura de órdenes: `ADMIN` ve todas; `TECNICO` solo las suyas; `CLIENTE`
    solo las propias.
- `/auth/me` devuelve el usuario completo (agrega `telefono`, `ciudad`,
  `fotoUrl`, `tallerId`). Cambio aditivo.
- Ownership: en `POST /citas` y `POST /vehiculos` el `usuarioId` sale del JWT,
  nunca del body. `GET /usuarios` queda restringido a ADMIN. Las lecturas se
  filtran por rol: el cliente solo ve sus vehículos, citas y órdenes; el
  técnico solo los vehículos/órdenes que tiene asignados; el admin ve todo.
- Los `DELETE` de talleres, servicios y técnicos son lógicos: ponen
  `activo = false`; los listados de cliente filtran `activo = true` y el admin
  puede pedir `?incluirInactivos=true`.

### 6.2 Endpoints nuevos o ampliados

Catálogo (ADMIN escribe, cualquier autenticado lee):

| Método | Ruta | Cuerpo |
|---|---|---|
| POST/PUT/DELETE | `/talleres`, `/talleres/{id}` | Taller (ya existe, se restringe a ADMIN) |
| POST | `/talleres/{id}/foto` | multipart `file` → guarda `foto_url` |
| POST/PUT/DELETE | `/servicios`, `/servicios/{id}` | Servicio con `tallerId` |
| POST | `/servicios/{id}/foto` | multipart `file` |
| GET/PUT | `/talleres/{id}/horarios` | PUT reemplaza la lista completa |
| GET | `/talleres/{id}/disponibilidad?fecha=YYYY-MM-DD&servicioId=` | slots libres |
| GET | `/usuarios?rol=tecnico&tallerId=` | lista filtrada |
| POST | `/usuarios/tecnicos` | `{nombre,email,password,telefono,tallerId}` |
| PUT | `/usuarios/{id}` | edición de técnico (sin tocar password salvo envío) |

Operación:

| Método | Ruta | Cuerpo / regla |
|---|---|---|
| POST | `/citas/{id}/convertir` | crea orden `RECIBIDA` con `usuarioId`, `servicioId`, `tallerId`, `vehiculoId`; `total = servicio.precio` (0 si la cita no tiene servicio); `numero = ORD-YYYY-####` correlativo |
| POST | `/citas/{id}/cancelar` | `CLIENTE` dueño o `ADMIN`; solo `PROGRAMADA`/`CONFIRMADA` |
| POST | `/ordenes/{id}/asignar-tecnico` | `{tecnicoId}` → `ASIGNADA` + evento |
| POST | `/ordenes/{id}/avance` | `{estado, nota}` transiciones permitidas → evento |
| POST | `/ordenes/{id}/pago` | `{metodo, monto, referencia}` → `pagos` + `PAGADA` + evento |
| POST | `/ordenes/{id}/cerrar` | exige pago `PAGADO` → `FINALIZADA` + evento |
| POST | `/ordenes/{id}/cancelar` | `ADMIN`; permitido antes de `PAGADA` |
| GET | `/ordenes/{id}/eventos` | timeline ordenado por fecha |
| GET | `/ordenes?estado=&tallerId=&tecnicoId=&clienteId=` | filtros combinables |

Disponibilidad: se generan inicios candidatos cada 30 min desde `hora_inicio`
hasta `hora_fin - duracion_servicio`, se descartan los que se solapan con citas
`PROGRAMADA` o `CONFIRMADA` del taller, y se devuelven `hora` + `disponible`.
Sin `servicioId` se usa duración 60 min.

### 6.3 Cloudinary

- `CloudinaryService.upload` aplica transformación al guardar:
  `f_auto,q_auto,w_1200,c_limit`. Se guarda la URL ya optimizada en
  `foto_url`.
- Nuevas categorías de adjunto: `ADMIN_TALLER`, `ADMIN_SERVICIO`.
- Límite existente: 5 MB, jpeg/png/webp.
- Perfil sigue usando `PUT /perfil` con `fotoUrl` ya subida.

## 7. App Android

### 7.1 Base

- Borrar el paquete `data/fake/` completo. `MapFragment` deja de sembrar
  talleres fake y usa `TallerRepositoryImpl`.
- Room versión 8 con `Migration(7, 8)` (no destructiva). Nuevas entidades:
  `HorarioEntity`, `PagoEntity`, `OrdenEventoEntity`, `TecnicoEntity`.
  Columnas nuevas en `CitaEntity`, `OrdenEntity`, `ServicioEntity`,
  `TallerEntity`, `UserEntity`.
- `SyncRepository`:
  - Pull: vehículos, órdenes, citas, talleres, servicios, usuarios, horarios,
    eventos, pagos.
  - Push: solo vehículos (comportamiento existente). Las demás escrituras
    requieren red: si no hay conexión, la pantalla muestra "Sin conexión" y no
    encola. No se implementa cola de conflictos ni IDs temporales.
  - El botón "Sincronizar" sigue siendo el disparador de pruebas; WorkManager
    queda en 15 min.
- Roles: `TokenStore` guarda el rol devuelto por `/auth/me`; `SplashFragment`
  revalida siempre que haya red; `RoleFragment` enruta según ese rol; los menús
  de admin/técnico solo se muestran si el rol coincide. Un 403 de la API se
  muestra como "Sin permisos" y no rompe la pantalla.

### 7.2 Imágenes

- Agregar Coil (`io.coil-kt:coil:2.7.0`, Java-friendly).
- Helper `ImagenRemota.cargar(imageView, url, fallback)`:
  - placeholder skeleton (shimmer simple con alpha, sin librería).
  - `error(R.drawable.img_fallback)`.
  - crossfade corto.
- Reemplazar `R.drawable.photo_garaje_1` y `photo_garaje_2` usados como foto
  de contenido por URLs reales de Cloudinary; los drawables quedan solo como
  fallback.
- Fotos requeridas: taller (lista y detalle), servicio (lista y detalle),
  avatar de perfil, vehículo.

### 7.3 Pantallas nuevas

Admin:
- `TallerFormFragment` (crear/editar + subir foto).
- `ServicioFormFragment` (crear/editar + foto).
- `HorarioTallerFragment` (editor de días y horas).
- `TecnicoFormFragment` (crear técnico y asignarlo a taller).
- `AsignarTecnicoSheet` (en detalle de OT).
- `CobroSheet` real (método, monto, referencia) sobre `PagoSheetFragment`.
- `CerrarOrden` en detalle de OT.

Cliente:
- `DetalleTallerFragment` con servicios, fotos y horarios reales. El flujo de
  reserva arranca aquí: taller → servicio → vehículo/fecha/slot → confirmar.
- `ReservaPaso2Fragment` con slots de `/disponibilidad` (ya no lista global de
  servicios ni taller autoseleccionado).
- `DetalleOtClienteFragment` con timeline de `orden_eventos`.

Técnico:
- `TecnicoDetalleOtFragment` con "Iniciar", "Reportar avance", "Terminar". El
  porcentaje de `avance` se deriva del estado (0/10/50/90/95/100) y no se envía
  desde la app; se elimina el checklist hardcodeado.

### 7.4 Pantallas existentes que se arreglan

- `DetalleOtAdminFragment`: fuera `TOTAL_OT = 57.50`, fuera `TECNICOS`
  hardcodeados, fuera `ESCRITURAS_HABILITADAS = false`.
- `OrdenAdapter`: fuera `FICHA_BLUEPRINT`; usa datos de Room/API.
- `ConfiguracionFragment`: deja de decir "Próximamente" y abre los editores
  reales.
- `SolicitudesFragment`: aprobar/rechazar/convertir con refresco de estado y
  manejo de error.
- `OrdenesAdminFragment`: filtros y detalle con datos reales.
- `TecnicoOrdenes`/`TecnicoDetalleOt`: solo órdenes asignadas al técnico
  autenticado.
- `MapFragment`: marcadores desde la API, sin seed fake.

## 8. Datos semilla

- Se actualizan los 3 usuarios existentes con contraseña `Usuario2026$`:
  - `admin@pits360.com` → rol `admin`
  - `tecnico@pits360.com` → rol `tecnico`, `taller_id = TALLER_1`
  - `cliente@pits360.com` → rol `cliente`
- Se mantienen talleres, servicios, vehículos, citas y órdenes actuales,
  backfilleados al cliente/taller semilla.
- Horarios semilla: L-V 08:00–17:00, Sábado 08:00–12:00 para ambos talleres.
- Multiservicio no se implementa.

## 9. Fases (cada una con build, tests y smoke)

**Fase 1 — Fundación**
Neon: columnas y tablas nuevas + backfill. API: entidades, repos, seguridad por
rol, `/auth/me` ampliado, seed. App: Room v8, borrar fakes, Coil + helper de
imágenes. El sync existente se mantiene; las entidades nuevas se agregan al sync
en la fase que crea su endpoint. Criterio: login de los 3 roles, 403 cruzado,
migración local sin perder datos, build verde.

**Fase 2 — Catálogo admin**
API: CRUD talleres/servicios/técnicos/horarios + fotos + disponibilidad.
App: pantallas admin de alta/edición con fotos y editor de horarios.
Criterio: el admin crea un taller, 2 servicios, 1 técnico y horarios; todo
aparece al reiniciar la app desde Neon.

**Fase 3 — Cliente**
App: directorio/detalle con fotos, horarios y servicios reales; reserva con
slots libres; mis órdenes. Criterio: el cliente agenda una cita en un slot
libre; el slot desaparece de la disponibilidad; la cita llega al admin.

**Fase 4 — Operación y cobro**
API: convertir cita, asignar técnico, avance, pago, cierre, eventos.
App: solicitudes → convertir; detalle admin → asignar; técnico → avanzar y
terminar; admin → cobrar y cerrar; cliente → tracking.
Criterio: flujo completo de punta a punta en Neon con los 3 usuarios.

**Fase 5 — E2E y pulido**
Emulador `Pixel_10_Pro_XL`, instalación del APK, recorrido de los 3 roles,
skeleton/fallback de imágenes, tiempos de carga, correcciones finales.
Criterio: los 3 flujos se completan en el emulador sin datos hardcodeados.

## 10. Criterios de aceptación globales

1. `admin@pits360.com`, `tecnico@pits360.com` y `cliente@pits360.com` entran con
   `Usuario2026$` y cada uno ve solo su rol.
2. Un `cliente` recibe 403 al llamar endpoints de admin; un `tecnico` no puede
   cobrar ni cerrar.
3. No queda ningún uso de `data/fake`, `FICHA_BLUEPRINT`, `TOTAL_OT`,
   `TECNICOS`, `HORARIOS` ni `ESCRITURAS_HABILITADAS`.
4. Las fotos de taller, servicio y perfil vienen de Cloudinary; ninguna foto de
   contenido sale de `R.drawable.photo_*`.
5. Toda imagen muestra skeleton y fallback.
6. El flujo cliente → admin → técnico → pago → cierre se completa y el cliente
   ve el tracking con los estados y fechas.
7. Room conserva los datos con la app sin red y el botón Sincronizar sube los
   cambios pendientes.
8. `.\gradlew.bat assembleDebug test` y `.\mvnw.cmd test` en verde.

## 11. Decisiones tomadas al planear (revisables)

1. No se agrega `usuarios.activo`; el rol basta para autorizar.
2. Los estados legacy se normalizan; las órdenes ya finalizadas no reciben un
   pago inventado.
3. Offline es de lectura: Room cachea; las escrituras requieren red.
4. El servidor deriva el dueño del JWT y filtra lecturas por rol.
5. Los DELETE son lógicos (`activo = false`).
6. Se incluye cancelar cita (cliente/admin) y cancelar orden (admin antes de
   pagar).
7. La reserva empieza en el taller: taller → servicio → vehículo/fecha/slot.
8. `total` sale del precio del servicio; si falta, el admin ajusta al cobrar.
9. `avance` se deriva del estado; no se envía desde la app.

## 12. Riesgos

- Volumen XL: cada fase debe cerrarse antes de la siguiente.
- El emulador local puede ser lento; el E2E se hace al final.
- Cloudinary: si las credenciales del `.env` están vencidas, las subidas fallan
  y se detecta en Fase 2.
- La migración Room 7→8 puede romper datos locales de builds anteriores; se
  escribe migración explícita y se prueba con un dispositivo con datos.
- `Adjunto.java` tiene duplicados internos preexistentes; no se refactoriza en
  este trabajo salvo lo necesario para las categorías nuevas.

## 13. Estado de implementación (2026-11-02)

Implementado y verificado en la rama `p3` de ambos repos:

- Fases 1–4 completas: modelo Neon, roles desde DB, catálogo admin con fotos,
  horarios y disponibilidad, reserva cliente, workflow técnico, pago y cierre,
  tracking.
- API: 171 tests verdes. App: build y tests verdes.
- E2E real en emulador: cita → convertir → asignar → iniciar → terminar →
  cobrar → cerrar → tracking visible para el cliente.
- Modo avión: las listas siguen funcionando desde Room.
- Fotos reales en Cloudinary con `f_auto,q_auto,w_1200`.

Limitaciones conocidas:

- La sincronización cada 30 s no se implementó (decisión del usuario:
  pospuesta; se usa el botón Sincronizar y WorkManager a 15 min).
- `mobile-next` no está operativo en esta máquina (`mobilecli` ausente); el E2E
  se hizo con `adb`.
- Mojibake preexistente en varios `strings.xml` (`A3`, `A-`): visible en la UI,
  no corregido para no ampliar el diff.
- No hay pasarela de pago; solo efectivo/transferencia registrados en `pagos`.

