# Plan — Splash + Logo (App) y Adjuntos Cloudinary (API + App)

> **Para agentes de ejecución:** usar superpowers:subagent-driven-development o superpowers:executing-plans. Pasos con `- [ ]`. NO ediciones fuera de los archivos autorizados de cada tarea.

**Fecha:** 17-10-2026 · **Proyectos:** App `DAM235-PROYECTO` (Java, `com.dramos.pits360`) · API `DAM235-PROYECTO-API` (Spring Boot, Java 21, `com.ues.dam.pits360`)

**Objetivo:** 2 frentes: (1) splash + logo + navegación limpia en la app; (2) tabla central de adjuntos (imágenes + PDFs + otros) subidos a Cloudinary vía endpoint multipart real, con enlaces por ID a `Vehiculo` y `Orden`, e integración completa en la app (selector de foto que sube a NUESTRA API y conecta el formulario de vehículo al repo real).

**REVISIÓN 2 (17-10-2026):** cambia el modelo por requisito del usuario: SIN columnas `foto_url` en entidades de negocio. Modelo copiado del proyecto anterior del alumno (`dawFinalProyect`, entidad `Adjunto` + pivote `evento_adjunto`): tabla central `adjunto` + pivote por dueño + FK directa del dueño principal. Detalles en B, C y D.

---

## A. Alcance y objetivos

| Frente | Objetivo | Entregable |
|---|---|---|
| **F1: Splash + Logo + Navegación** (solo app) | Logo vectorial (glyph + badge), icono launcher coherente, splash animado, navegación sin retorno a Splash | Elementos gráficos, `res/anim/*`, `SplashFragment.java` con `NavOptions` correctas |
| **F2: Adjuntos Cloudinary** (API + app) | Entidad central `Adjunto` (imagen/PDF/otros) con subida a Cloudinary, pivote `orden_adjunto` (evidencias múltiples) + FK `vehiculo_id` (foto principal del vehículo), endpoint multipart de subida/asignación, listado por dueño, borrado seguro, y app con selector de foto que sube a la API y conecta el formulario de vehículo al repo real | `Adjunto`, `OrdenAdjunto`, `AdjuntoService`, `CloudinaryService`, `AdjuntoController`, repos, UI de foto en app |

**Fuera de alcance (explícito, YAGNI):** guardar bytes en Neon, subida directa app→Cloudinary, capa DTO, migraciones manuales, pantalla de evidencias de una Orden en la app (la API queda lista; la pantalla de OT se valida al tocar código — a verificar si existe UI de detalle de orden).

---

## B. Contrato de API de adjuntos (definitivo)

Base: context-path `/api` ya configurado. Rutas del controller *sin* `/api` (el prefijo lo añade Spring). Envelope `{data,message,method}` lo aplica el `ResponseWrapperAdvice` global; el controller devuelve solo el body.

**Decisión de definición:** `Adjunto` es una entidad central de tipo genérico (imagen/PDF/otros). Endpoint de subida = sube a Cloudinary, inserta el `Adjunto` (sin dueño) y opcionalmente lo asigna a su dueño en la misma llamada additive: una llamada, operación atómica conceptual, cero orphan-rows de DB.

### Nuevo — `AdjuntoController` (`@RestController @RequestMapping("/adjuntos")`)

| Método | Ruta completa | Consumes | Params | Respuesta (dentro del envelope) |
|---|---|---|---|---|
| `POST` | `/api/adjuntos` | `multipart/form-data` | `@RequestParam("file") MultipartFile file` (obligatorio), `@RequestParam("carpeta") String carpeta` (`vehiculos` \| `ordenes`, obligatorio), `@RequestParam("vehiculoId")` o `@RequestParam("ordenId")` (opcional, mutuamente excluyentes), `@RequestParam("descripcion")` (opcional, ≤500) | `200`, `data` = `Adjunto` persistido |
| `GET` | `/api/adjuntos/vehiculo/{vehiculoId}` | — | — | `200`, `data` = lista de `Adjunto` (foto principal del vehículo; 0..1) |
| `GET` | `/api/adjuntos/orden/{ordenId}` | — | — | `200`, `data` = lista de `OrdenAdjunto` (evidencias) para render (incluye `descripcion`, `visible`, `esPrincipal`) |
| `DELETE` | `/api/adjuntos/{adjuntoId}` | — | — | `200`, `data` = `{adjuntoId, eliminado:true}`. `@Transactional`: destroy en Cloudinary (`resourceType` según tipo) + delete de DB |

Notas:
- `CARPETA` mapea a `resource_type` de Cloudinary: `vehiculos`/`ordenes` con archivo imagen → `image`; PDF → `raw`.
- **Vehículo sin foto previa:** el flujo es create del vehículo primero, luego `POST /api/adjuntos` con `vehiculoId`. El `POST /api/vehiculos` NO cambia su JSON.
- **Código `415/404` del dueño:** si `vehiculoId`/`ordenId` no existe → `ApiException(404, "Vehículo/Orden no encontrada")`.
- **`@RequestParam("file")` sobre `@RequestPart`:** patrón del proyecto (sin DTO), funciona sin config extra.
- **`401` sin token:** resuelto por la capa de seguridad existente (a verificar config actual), el controller hereda la protección por defecto.

**Errores:** `400` (file ausente/tipo/`carpeta`/tamaño/`descripcion` demasiado larga/dueño doble), `413` (`MaxUploadSizeExceededException`), `404` (dueño inexistente al asignar, `adjuntoId` inexistente al borrar), `401` (seguridad).

**JSON de ejemplo — éxito `POST /api/adjuntos`:**

```json
{
  "data": {
    "adjuntoId": "3f1c8e62-9a41-4b8e-9c2f-7d5a1b4e6f83",
    "fechaCreacion": "2026-10-17T10:23:45",
    "url": "https://res.cloudinary.com/<cloud>/image/upload/v1/pits360/vehiculos/abc123.jpg",
    "publicId": "pits360/vehiculos/abc123",
    "tipoArchivo": "imagen",
    "formato": "jpg",
    "tamano": 238400,
    "nombreOriginal": "foto_coche.jpg"
  },
  "message": "Adjunto subido",
  "method": "POST"
}
```

**JSON de ejemplo — éxito `DELETE`:**

```json
{ "data": { "adjuntoId": "3f1c8e62-...", "eliminado": true }, "message": "Adjunto eliminado", "method": "DELETE" }
```

**Regla del contrato:** `publicId` SIEMPRE se guarda en la fila `adjunto` (sin él no hay cleanup). La app nunca recibe artifacts de Cloudinary, solo la URL y metadatos.

---

## C. Esquema de datos — tabla central de adjuntos

### `Adjunto` (adaptación verbatim del proyecto del alumno; único cambio: el ID, ver C.4)

```java
@Data
@Entity
@Table(name = "adjunto")        // sin schema "ema" — el proyecto nuevo usa default (public); a verificar si hay @Table con schema en entidades existentes
public class Adjunto {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)   // DECISIÓN 1 abajo: UUID String(36) por ADR-8
    @Column(name = "adjunto_id", length = 36, nullable = false, updatable = false)
    private String adjuntoId;

    @CreationTimestamp
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "url", nullable = false, length = 250)
    private String url;

    @Column(name = "public_id", nullable = false, length = 100)
    private String publicId;

    @Column(name = "tipo_archivo", nullable = false, length = 20)
    private String tipoArchivo;      // "imagen" | "video" | "audio" | "pdf" | "word" | "excel" | "otro"

    @Column(name = "formato", nullable = false, length = 50)
    private String formato;

    @Column(name = "tamano", nullable = false)
    private Long tamano;

    @Column(name = "nombre_original", nullable = false, length = 150)
    private String nombreOriginal;

    // ---- Enlaces por FK (ver C.2) ----
    @Column(name = "vehiculo_id", length = 36)   // nullable: foto principal del vehículo
    private String vehiculoId;

    @Column(name = "orden_id", length = 36)      // nullable: evidencia de una Orden
    private String ordenId;
}
```

> La FK va como columna simple `String` + validación en el servicio, NO como `@ManyToOne`:
> las 5 entidades del proyecto usa UUID String(36) como PK lógica (ADR-8); para el contraste (a verificar: `glob **/Vehiculo.java` para confirmar cómo mapean las relaciones hoy) el `@ManyToOne` directo acoplaría la gestión (fetch/lazy) a un módulo "genérico" que no necesita saber de OTs/vehículos. Copia el *modelo* del proyecto anterior (tabla central + pivote + FK del dueño principal), no su estilo `@ManyToOne` obligatorio (ver C.3).

### C.1 — `OrdenAdjunto` (pivote, model *verbatim* del `evento_adjunto` del alumno, sin `@ManyToOne`)

**CORRECCIÓN 17-10-2026 (verificada en `entities/Orden.java:20-23,44-47`):** el proyecto declara explícitamente *"Sin FK DDL: `vehiculoId` y `tallerId` son ids sueltos"*. Por eso el pivote usa **columnas `String` sueltas**, no `@ManyToOne`: (a) respeta la convención del proyecto, (b) evita proxies `LAZY` al serializar `List<OrdenAdjunto>` en la respuesta, (c) el usuario pidió literalmente "amarrarlo a otras teniendo el id".

```java
@Data
@Entity
@Table(name = "orden_adjunto")
public class OrdenAdjunto {
    @Id
    @Column(name = "orden_adjunto_id", length = 36, nullable = false)
    private String ordenAdjuntoId;   // generado por el servicio (ADR-8)

    @Column(name = "orden_id", length = 36, nullable = false)
    private String ordenId;

    @Column(name = "adjunto_id", length = 36, nullable = false)
    private String adjuntoId;

    @Column(name = "descripcion", length = 500)          // nullable, como en el viejo
    private String descripcion;

    @Column(name = "visible")                            // default true en prePersist o en Java si es nueva fila
    private Boolean visible = true;

    @Column(name = "es_principal")                       // ADICIÓN: portada de la OT
    private Boolean esPrincipal = false;
}
```

### C.2 — Decisión 2: estrategia de enlace (por defensa + futuro)

| Opción | Pro | Contra | Veredicto |
|---|---|---|---|
| **Pivote genérico (`vehiculo_adjunto` + `orden_adjunto`)** | Defendible: copia un modelo ya parseado y explicado ante tribunal; soporta varios adjuntos por registro; soporta reusar la misma foto en varias filas | Doble tabla para un caso simple (foto del vehículo) | **Parcial: pivote solo para Orden** |
| **FK nullable en `adjuntos` (`vehiculo_id`, `orden_id`)** | Simple, FK real, cero pivote extra para Vehículo | Si una Orden necesitara múltiples evidencias con hidden fields, el pivote la parsea mejor y la FK simple no puede repetir `adjunto` en 2 filas | **Adoptada para el enlace físico** |
| **Polimórfica (`entidad` + `entidad_id` en el adjunto)** | 1 columna genérica | **Sin FK real, costoso de explicar en la defensa, bugs típicos de integridad** | **Descartada** |

**Decisión final (modelo literal del alumno, adaptado):**
1. **Vehículo → foto principal:** columna `vehiculo_id` nullable FK **directa en `adjunto`** (máx 1 foto por vehículo hoy, sin pivote; extensible a pivote si el futuro pide galería). FK da integridad referencial real.
2. **Orden → evidencias múltiples:** pivote `orden_adjunto` (con `descripcion`, `visible`, `es_principal`), **mismo patrón que `evento_adjunto`** — soporta N evidencias por OT y, si fuera necesario, la MISMA imagen en 2 filas de pivote (dos referencias al mismo `adjunto_id`), exactamente como en el proyecto anterior. Pregunta seguridad del tribunal: "¿puedo reusar una foto?" → SÍ, pivote separa referencia de archivo.
3. El `Adjunto` puede quedar con `vehiculoId` y `ordenId` ambos `null` (huérfano de DB temporal; el service lo limpia o lo asigna en la misma transacción, ver E.4).

### C.3 — Decisión 3: campos extra del pivote

| Campo | ¿La app lo necesita? | Uso |
|---|---|---|
| `descripcion` (500, nullable) | Sí (opcional en UI de evidencias, campo texto libre al añadir foto a una OT) | Caption de la evidencia |
| `visible` (Boolean, default true) | Sí (futuro: filtro por rol — ocultar evidencia interna al cliente) | Filtro en queries de listado |
| `es_principal` (Boolean, default false) | Sí (la OT necesita una portada para el thumbnail en lista) | 1 por orden: lo reasigna el service al subir cada evidencia (si llega como principal, desactiva la anterior en la misma tx) |

Sobre el **vehículo** no hace falta pivote: la FK directa `adjuntos.vehiculo_id` resuelve "foto principal" (aunque técnicamente la FK no impone 0..1 — para forzarlo, el service reemplaza la fila: reasigna + destruye la anterior, un vehículo por regla tiene una sola foto).

### C.4 — Cómo las crea `ddl-auto: update`

`ddl-auto: update` ejecuta `CREATE TABLE adjunto`, `CREATE TABLE orden_adjunto` y sus FKs sobre Neon al primer arranque con las nuevas entidades, sin migración manual. Ninguna tabla existente cambia (NINGUNA columna `foto_url` en `vehiculo` ni `orden` — decisión del usuario). Verificación del validator: `select * from information_schema.tables where table_name in ('adjunto','orden_adjunto')` tras arrancar.

---

## D. Modelo de negocio (equivalente del CloudinaryService del alumno, extendido)

### D.1 — Capas (patrón del alumno, `@PostConstruct`, credenciales con `@Value`)

| Clase | Responsabilidad |
|---|---|
| `CloudinaryService` (helpers) | `upload(MultipartFile, String carpeta) → ImagenSubidaDTO` (record `secureUrl, publicId, formato, tamano, nombreOriginal, tipoArchivo`) y `delete(String publicId, String tipoArchivo)` que mapea `resourceType` = `"imagen".equals(tipoArchivo) ? "image" : "raw"` y llama `uploader().destroy(publicId, resourceType)`. Mismo patrón del `CloudinaryService` del proyecto anterior (`@Value("${cloudinary.cloud-name|api-key|api-secret}")`, `@PostConstruct` → `new Cloudinary(ObjectUtils.asMap(...))`) |
| `AdjuntoService` (management, `@Transactional` en delete) | Validación de blindaje (E). Sube por `CloudinaryService`, **persiste** `Adjunto` con los metadatos y asigna `vehiculoId`/`ordenId`. Delete: destroy Cloudinary primero + delete del registro + reasignación de pivote (`@Transactional`). Reemplazo: sube nuevo → reasigna FK/pivote → guarda → **después** destruye el anterior (mismo orden que el proyecto anterior) |
| `AdjuntoRepository` | `findByVehiculoId`, `findByOrdenId` (vía pivote), `findById`. Jamás `deleteByVehiculoId` directo (todo borrado pasa por el service para el cleanup de Cloudinary) |
| `OrdenAdjuntoRepository` | Repositorio del pivote: `findByOrdenId` |

### D.2 — Decisión F2 (usuario preguntó): dependencies

```xml
<!-- pom.xml de la API (Maven, Spring Boot 4.1.1, Java 21) -->
<dependency>
    <groupId>com.cloudinary</groupId>
    <artifactId>cloudinary-http5</artifactId>
    <version>2.5.0</version>
</dependency>
```

Elección de `cloudinary-http5` en lugar de `cloudinary-http44`: Java 21 + HttpClient 5 del SDK; `http44` arrastra Apache HttpClient 4.x. La API pública del SDK (`Cloudinary`, `uploader().upload`, `uploader().destroy`, `ObjectUtils.asMap`) es idéntica en ambas, así que el `CloudinaryService` del proyecto anterior del alumno sirve de referencia directa. **CORRECCIÓN (revisión 3, 17-10-2026):** la API es **Maven**, no Gradle: en `DAM235-PROYECTO-API` no existen `gradle/libs.versions.toml` ni `build.gradle.kts`; el build es `pom.xml` + `mvnw.cmd`. Versión resuelta con build real: **`com.cloudinary:cloudinary-http5:2.5.0`** (no hizo falta el fallback `cloudinary-http44:1.34.0`). Verificación: `\mvnw.cmd -q -DskipTests compile` + `\mvnw.cmd test` → **21 tests verdes** (5 auth + 4 vehículos + 8 categoría + 4 JWT).

---

## E. Configuración y blindaje free-tier

### E.1 — `.env` de la API (gitignored)

```
CLOUDINARY_CLOUD_NAME=...
CLOUDINARY_API_KEY=...
CLOUDINARY_API_SECRET=...
```

### E.2 — `application.yml` (API)

```yaml
cloudinary:
  cloud-name: ${CLOUDINARY_CLOUD_NAME}
  api-key: ${CLOUDINARY_API_KEY}
  api-secret: ${CLOUDINARY_API_SECRET}

spring:
  servlet:
    multipart:
      max-file-size: 6MB      # > 5MB de la regla de negocio: el validator devuelve 400 con mensaje claro, no el 413 bruto
      max-request-size: 12MB  # margen sobre 6MB por archivo
```

`spring.config.import: optional:file:./.env[.properties]` ya existe → sin cambios en el mecanismo.

### E.3 — Regla de oro (seguridad)

Las 3 credenciales viven en `.env` del servidor, NUNCA en el repo ni en la app. La app no conoce Cloudinary: sube a `POST /api/adjuntos` con su token normal y la API firma/sube contra Cloudinary. Si alguien extrae el APK, no obtiene credenciales. La app no declara dependencia de Cloudinary (solo Retrofit Multipart).

### E.4 — Blindaje free-tier Cloudinary (25GB storage + 25GB bandwidth/mes)

| Blindaje | Regla concreta |
|---|---|
| **Tamaño** | ≤ 5 MB por archivo. Validado en `AdjuntoService` (`file.getSize() > 5*1024*1024 → ApiException 400`) ANTES de llamar a Cloudinary |
| **Tipos** | Hoy: `image/jpeg`, `image/png`, `image/webp`, `application/pdf` (la tabla central soporta más tipos por diseño; los aceptamos bajo demanda). El resto → 400. `tipoArchivo` se infiere de `contentType` (`image/*→"imagen"`, `application/pdf→"pdf"`, resto → no permitido hoy). Video/audio/Office: diseño listo, activación diferida |
| **Folder por entidad** | `pits360/vehiculos` y `pits360/ordenes` (service acepta solo esas 2). Limpieza manual trivial en panel Cloudinary |
| **Sufijo auto** | NO mandar `public_id` a Cloudinary: lo genera único automáticamente |
| **Límite por dueño** | Vehículo: 1 foto (reasignar el `vehiculo_id`, no acumular). Orden: sin límite duro de evidencias, pero el service rechaza subir >20 por Orden (protección) |
| **Reemplazo foto vehículo** | Service `@Transactional`: destroy Cloudinary de la anterior DESPUÉS de confirmar la subida de la nueva; reasignar `vehiculo_id` al nuevo `adjuntoId` |
| **Orden vs destroy del adjunto** | Si se elimina una fila de pivote NO hay que destruir la imagen si está referenciada en otro dueño por diseño del pivote — destroy solo cuando el `Adjunto` pierde su ÚLTIMA referencia (el service consulta antes de delete). Foto de vehículo: destroy directo (FK 1:1) |
| **Huérfanos de Cloudinary** | Subida OK pero asignación fallida → el service, en la misma excepción, intenta destroy de lo recién subido y loguea. NO cron de limpieza (YAGNI); folder hace trivial la limpieza manual |

---

## F. Frente 1 — Plan app (splash + logo + navegación)  [*sin cambios*]

| # | Tarea | Archivos (create/modify) | Agente | Depende |
|---|---|---|---|---|
| F1.1 | Vectorial del logo: glyph + badge | Create `res/drawable/ic_logo_glyph.xml`, `res/drawable/ic_logo_badge.xml` | `ui-designer` | — |
| F1.2 | Icono launcher coherente. Adaptive (API 26+); API 24-25 → mismo vector como `ic_launcher.png` fallback (agente verifica densidades actuales con `glob res/mipmap-*`) | Create/modify `res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_foreground.xml`, `ic_launcher_background.xml`; fallback `mipmap-*/ic_launcher.png` | `ui-designer` | F1.1 |
| F1.3 | Animaciones splash: `fade_in.xml` + `scale_up.xml` (alpha 0→1, scale 0.9→1.0, ~700ms, `DecelerateInterpolator`) | Create `res/anim/fade_in.xml`, `res/anim/scale_up.xml` | `ui-designer` | F1.1 |
| F1.4 | `SplashFragment.java`: aplicar badge + animaciones; **fix de navegación**: `new NavOptions.Builder().setPopUpTo(R.id.splashFragment, true).setLaunchSingleTop(true).build()` → back desde Login **sale de la app** | Modify `ui/splash/SplashFragment.java` (ruta exacta a verificar con `glob`) | `mobile-coder` | F1.3 |

No-solapamiento: F1.1-F1.3 solo recursos; F1.4 solo Java.

---

## G. Frente 2 — Plan API + app (adjuntos)

**Cambios clave frente a la revisión 1:** la app ya no manda `fotoUrl` en el JSON de `Vehiculo`; sube el adjunto DESPUÉS de crear el vehículo, con `vehiculoId`. La capa API es `Adjunto*` (genérica), no `Imagen*`.

| # | Tarea | Archivos | Agente | Depende |
|---|---|---|---|---|
| F2.1 | Añadir dependencia a `pom.xml` (`cloudinary-http5`, **versión resuelta y verificada: 2.5.0**) | `pom.xml` (API) | `backend-coder` | — |
| F2.2 | Config: `cloudinary.*` en `application.yml` + `spring.servlet.multipart.*` (E.2). Añadir 3 claves a `.env.example` si existe (el `.env` real lo maneja el usuario local) | `application.yml` (API), `.env.example` (si existe) | `backend-coder` | — |
| F2.3 | `CloudinaryService` (helpers): patrón verbatim del alumno (`@Value` ×3 + `@PostConstruct`), métodos `upload(MultipartFile, carpeta)` y `delete(publicId, tipoArchivo)` con el mapeo `resourceType` de D.1. Errores → `ApiException` (no `Optional.empty()`: el handler global ya sabe envolver y el contrato 400/404/413 exige códigos) | Create `src/main/java/com/ues/dam/pits360/helpers/CloudinaryService.java` (a verificar el paquete real de helpers con `glob`) | `backend-coder` | F2.1, F2.2 |
| F2.4 | Entidades: `Adjunto.java` (verbatim de C con UUID String(36)) y `OrdenAdjunto.java` (verbatim de C.1). Repos `AdjuntoRepository` + `OrdenAdjuntoRepository` | Create `entity/Adjunto.java`, `entity/OrdenAdjunto.java`, `repositories/*Repository.java` (a verificar nombres/plural de paquetes con `glob`) | `backend-coder` | F2.1 |
| F2.5 | `AdjuntoService`: valida E.4; sube y persiste; asignación (`vehiculoId`/`ordenId` + para pivote de OT crea `OrdenAdjunto` con campos de C.3, `es_principal` reasigna dentro de tx); `delete` `@Transactional` (destroy Cloudinary + delete fila + limpiar pivote). Reemplazo foto vehículo según E.4 | Create `services/AdjuntoService.java` (o paquete de servicios real — verificar) | `backend-coder` | F2.3, F2.4 |
| F2.6 | `AdjuntoController`: `@RestController @RequestMapping("/adjuntos")` con las 4 rutas de B (POST multipart, GET vehículo, GET orden, DELETE). Respuesta con el estilo de los controllers existentes (verificar cómo usan `HandlerResponse`/indicador en `glob`) | Create `controller/AdjuntoController.java` | `backend-coder` | F2.5 |
| F2.7 | `MaxUploadSizeExceededException → 413` en el `GlobalExceptionHandler` existente (envelope de error del proyecto) | Modify `GlobalExceptionHandler.java` (ruta a verificar) | `backend-coder` | F2.5 |
| F2.8 | Tests API: validación (400 tipo inválido / tamaño >5MB / `carpeta` inválida / ambos dueños o ninguno), 413 handler, DELETE de `adjuntoId` inexistente → 404, GET listado por dueño. Reutilizar el estilo de los 13 tests existentes (verificar con `glob src/test/**/*.java`) | Create tests `src/test/java/com/ues/dam/pits360/...` | `test-writer` | F2.6, F2.7, F2.4 |
| F2.9 | Validación real: `mvnw test` verde + API en marcha + `curl.exe --noproxy "*" -F "file=@test.png" -F "categoria=CLIENTE_VEHICULO" -F "vehiculoId=<id real>" http://localhost:8080/api/adjuntos` → 200 + `data.url` de Cloudinary accesible (200) + fila en la tabla `adjunto` de Neon + `DELETE /api/adjuntos/{id}` que destruye el asset (su URL pasa a 404). **Verificación real contra Cloudinary: no negociable** | — | `validator` | F2.8 |
| F2.10 | Retrofit (app): añadir `@Multipart @POST("adjuntos")` con `@Part MultipartBody.Part file`, `@Part("carpeta") RequestBody`, `@Part("vehiculoId") RequestBody` (nullable), `@GET @Path("adjuntos/vehiculo/{id}")`, `@DELETE("adjuntos/{id}")`. Deserializar envelope real `{data,message,method}` (mirar cómo el repo existente lo parsea) | Modify interfaz Retrofit de la app (ruta a verificar: `glob app/src/main/java/com/dramos/pits360/data/**` para red/retrofit) | `mobile-coder` | F2.9 |
| F2.11 | Conectar formulario al repo real + flujo de foto: `AnadirVehiculoFragment` usa `VehiculoRepositoryImpl` (Room + Retrofit real, no fakes). Selector: `ActivityResultContracts.PickVisualMedia` (API 24-25: fallback `GetContent`; sin deps nuevas). Al guardar: **create vehículo primero → POST /api/adjuntos con `vehiculoId` → si el upload falla, avisar pero NO revertir el vehículo (foto es opcional, se puede reintentar)**. Preview: cargar `data.url` del `Adjunto` en `ImageView`. Si el vehículo ya tenía foto, flujo de reemplazo: subir nuevo (con `vehiculoId`, el service reasigna + destruye la vieja en el mismo request) | Modify `ui/cliente/AnadirVehiculoFragment.java` (mínimo DI manual en el fragment, sin introducir Hilt/otras arquitecturas) | `mobile-coder` | F2.10 |
| F2.12 | Revisión front 2: contrato B, api_secret solo en API, flujo de delete/reemplazo correcto, sin dependencia Cloudinary en la app | — | `reviewer` | F2.11 |

---

## H. DAG de tareas

IDs F1.x/F2.x de las tablas anteriores. **Paralelizables:** `{F1.1, F2.1, F2.2}` juntos; `{F2.3, F2.4}` (tras F2.1/2.2) y `{F1.3}` en paralelo; `{F2.5, F2.6, F2.7, F1.4}` en paralelo; `{F2.8}` y `{F2.10}` (aún no dependiente de F2.9) en paralelo. En serie: F1.2 tras F1.1; F2.9 tras todo lo API; F2.11 tras F2.9+F2.10; F2.12 al final.

| ID | Agente | Archivos autorizados | Depende de | Criterio de aceptación | Estado |
|---|---|---|---|---|---|
| F1.1 | `ui-designer` | `res/drawable/ic_logo_glyph.xml`, `ic_logo_badge.xml` | — | 2 vectores válidos (build no falla en `assembleDebug`) | ✅ 17-10 |
| F1.2 | `ui-designer` | `res/mipmap-*` | F1.1 | Adaptive icon en v26; fallback API 24-25 muestra el logo | ✅ 17-10 |
| F1.3 | `ui-designer` | `res/anim/fade_in.xml`, `res/anim/scale_up.xml` | — | Animaciones parseables, sin crash al inflarlas | ✅ 17-10 |
| F1.4 | `mobile-coder` | `SplashFragment.java` | F1.3 | Splash animado; back desde Login **cierra la app**; `NavOptions` exactas | 🟡 17-10 (cableado; falta verificación visual) |
| F2.1 | `backend-coder` | `pom.xml` (API) | — | `mvnw test` compila; versión de Cloudinary resuelta y registrada (**2.5.0**) | ✅ 17-10 |
| F2.2 | `backend-coder` | `application.yml` (API), `.env.example` | — | Keys y límites multipart presentes; la API arranca sin credenciales configuradas (el fallo es lazy en `@PostConstruct`, solo al usar el servicio) | ✅ 17-10 (YAML corregido) |
| F2.3 | `backend-coder` | `helpers/CloudinaryService.java` (create) | F2.1, F2.2 | upload devuelve `ImagenSubidaDTO`; delete aplica `resourceType` = `image` si `tipoArchivo=="imagen"`, si no `raw`; errores = `ApiException` | ✅ 17-10 |
| F2.4 | `backend-coder` | `Adjunto.java`, `OrdenAdjunto.java`, 2 repos (create) | F2.1 | Tablas `adjunto` y `orden_adjunto` generadas por `ddl-auto: update`; SIN columnas `foto_url` en `vehiculo` ni `orden` | ✅ 17-10 |
| F2.5 | `backend-coder` | `AdjuntoService.java` (create) | F2.3, F2.4 | Persiste `Adjunto` + asignación de dueño; pivote OT con `descripcion/visible/es_principal`; delete/replace en tx | ✅ 17-10 |
| F2.6 | `backend-coder` | `AdjuntoController.java` (create) | F2.5 | 4 rutas de B con verbos/params exactos; response enfundado por el advice global | ✅ 17-10 |
| F2.7 | `backend-coder` | `GlobalExceptionHandler.java` (modify) | F2.5 | `MaxUploadSizeExceededException → 413` con envelope de error | ✅ 17-10 |
| F2.8 | `test-writer` | tests API (create) | F2.6, F2.7, F2.4 | Tests de 400 multicase/404/GET por dueño; estilo de los 13 existentes | 🟡 17-10 (8 tests whitelist; faltan service/controller) |
| F2.9 | `validator` | — (solo ejecución) | F2.8 | Smoke test real: uploads 200, validaciones 400/413/404/401 exactas, delete destruye en Cloudinary y limpia la fila | 🔄 en curso |
| F2.10 | `mobile-coder` | interfaz Retrofit (app) | F2.9 | Endpoints multipart declarados; envelope parsea como otros métodos del repo | 🔄 en curso |
| F2.11 | `mobile-coder` | `AnadirVehiculoFragment.java` | F2.10 | Foto sube a API después de crear el vehículo; preview carga `data.url`; si upload falla, vehículo queda creado + aviso; flujo de reemplazo funciona | 🔄 en curso |
| F2.12 | `reviewer` | — | F2.11 | Veredicto APROBADO o cambios resueltos; sin api_secret en cliente | ⬜ pendiente |

---

## I. Riesgos y decisiones abiertas

| Riesgo | Mitigación / decisión |
|---|---|
| ID del `Adjunto` y del pivote | **Decisión final (revisión 3):** los dos usan **UUID `String(36)` generado en el servicio** (ADR-8). El pivote **no** lleva `Long IDENTITY` ni `@ManyToOne`: columnas `String` sueltas `ordenId`/`adjuntoId`, respetando la convención del proyecto (`Orden.java:20-23`, "sin FK DDL") y evitando proxies LAZY en la respuesta. Es literalmente lo que pidió el usuario: *"amarrarlo a otras teniendo el id"* |
| Icono launcher en API 24-25 (sin adaptive icon) | Fallback `mipmap-*/ic_launcher.png` del glyph. Agente F1.2 verifica densidades actuales al tocar |
| Riesgo de cuota free-tier Cloudinary (25GB) | Mitigado: límite 5MB, tipos restrictivos, delete al reemplazar, destroy en lambda de borrar adjunto + cleanup en asignación fallida. Sin cron (YAGNI), folder para limpieza manual |
| Reemplazo de imagen: aceptabilidad del orden destroy Cloudinary/DB | Orden exacta definida en `E.4` (upload nuevo → reasignar → guardar → destroy el anterior en la misma tx). Riesgo de huérfano en Cloudinary si el proceso muere a mitad: la taxonomía `pits360/...` (K.1) permite limpieza manual; NO se implementa retry/reconciliador |
| Versión del SDK `cloudinary-http5` | ✅ **Resuelta: 2.5.0** con build real (17-10-2026). Fallback documentado y no usado: `cloudinary-http44:1.34.0` |
| 401 «sin token» no confirmado | El config de seguridad actual de la API no está comprobado. El controller hereda la protección por defecto; el test-writer puede confirmar el comportamiento con los helpers usados en los 13 tests existentes |
| Estructura de paquetes (helpers, entities, repositories) y de repos/retrofit en la app no verificados rutas exactas | Cada agente hace `glob` de la estructura real antes de crear archivos. NO crear carpetas nuevas personalizadas: seguir el patrón existente |
| `PhotoView`/Coil/Glide ausentes | NO añadir. Preview = `ImageView` con la `url` CDN del adjunto (Cloudinary sirve la imagen optimizada, no descarga bytecode directo). YAGNI para thumbnails (Cloudinary ya da transformaciones por query param si se pide más adelante) |
| Pantalla de evidencias de una Orden no existe (probablemente) | La API queda lista (`GET /api/adjuntos/orden/{id}`, POST con `ordenId`); NO crear pantalla nueva en la app (YAGNI). Queda pendiente para otra historia — decisión del usuario |

---

## J. Criterios de aceptación globales

```bash
# App (desde DAM235-PROYECTO)
.\gradlew.bat test            # verde
.\gradlew.bat assembleDebug   # verde

# API (desde DAM235-PROYECTO-API)
.\mvnw.cmd test               # verde (21 tests: 13 existentes + 8 de categoría)
```

Y de aceptación manual:
1. Subida real verificada con las credenciales de Cloudinary del `.env` (clave nueva del usuario, verificada 17-10): `curl.exe --noproxy "*" -F "file=@test.png" -F "categoria=CLIENTE_VEHICULO" -F "vehiculoId=<id real>" http://localhost:8080/api/adjuntos` → `data.url` accesible + fila en la tabla `adjunto` de Neon + borrado con `DELETE` que destruye el asset.
2. Back desde Login **sale de la app** (no vuelve a Splash).
3. Splash animado con el logo/badge nuevo; el icono del launcher es el nuevo en API 24 (emulador/dispositivo).
4. Formulario "Agregar Vehículo" persiste datos vía repo real y la foto queda asociada por `vehiculo_id` (0..1) — confirmado en Neon/Panel Cloudinary.
5. Reemplazar la foto del vehículo NO deja la anterior en Cloudinary (delete del folder tras reemplazo).
6. Veredicto de `reviewer` integrado.

---

## Referencias cruzadas

- Especificación previa del plan original (revisión 1 con columnas `foto_url`): **superseded** por esta revisión 2. Simon la diferencia si algún agente generado con la revisión 1 sigue vivo.
- Proyecto de referencia del alumno: `dawFinalProyect/src/main/java/com/daw135/dawFinalProyect/helpers/CloudinaryService.java` + `Adjunto.java` (código pegado en C de este plan, fuente de verdad del patrón).


---

## Anexo K — Revisión 3 (17-10-2026, ejecución real)

### K.1 — Taxonomía de carpetas en Cloudinary (requisito del usuario: *"que todo quede en mi home/pits360"*, separado por rol y entidad)

El cliente **nunca** manda una ruta: manda una **categoría** de una lista blanca y el **servidor compone la ruta**. Los ids se validan con regex UUID (`^[0-9a-fA-F-]{36}$`) antes de componer. Categoría fuera de la lista → `400`.

| Categoría | Carpeta final en Cloudinary | Quién sube |
|---|---|---|
| `APP_LOGOS` | `pits360/app/logos` | admin (assets de marca) |
| `APP_SPLASH` | `pits360/app/splash` | admin |
| `APP_ICONOS` | `pits360/app/iconos` | admin |
| `ADMIN_CATALOGO` | `pits360/admin/catalogo` | admin |
| `CLIENTE_PERFIL` | `pits360/clientes/{usuarioId}/perfil` | cliente |
| `CLIENTE_VEHICULO` | `pits360/clientes/{usuarioId}/vehiculos/{vehiculoId}` | cliente |
| `TECNICO_PERFIL` | `pits360/tecnicos/{usuarioId}/perfil` | técnico |
| `ORDEN_EVIDENCIA` | `pits360/ordenes/{ordenId}/evidencias` | técnico |
| `ORDEN_DOCUMENTO` | `pits360/ordenes/{ordenId}/documentos` | técnico / admin |

`usuarioId` se **deriva del token en el servidor**; si el cliente manda uno ajeno → `403` (cierra un IDOR de carpetas).

### K.2 — Incidencias de ejecución (resueltas)

- `application.yml` quedó con **YAML inválido** al insertar los bloques `multipart`/`cloudinary` (claves de `jpa` huérfanas, `mapping values are not allowed here` en la línea 23) → la API no arrancaba. Corregido por el orquestador y verificado con arranque real (`Started Pits360Application`, **8 repositorios JPA**, sin errores).
- Una instancia vieja de la API seguía ocupando el 8080 y **no aparecía** en `Get-NetTCPConnection`; se localizó con `netstat -ano` y se terminó (PIDs 24432 y 15328).
- En esta máquina `curl.exe` contra `localhost` requiere `--noproxy "*"`: sin el flag, el resultado se confunde con el de la propia API.
- SDK de Cloudinary: `cloudinary-http5:2.5.0` (resuelta con build real, sin fallback).

### K.3 — Pendientes arrastrados del audit previo

1. `btn_guardar` tapado por el teclado en `AnadirVehiculoFragment` (se aborda con F2.11).
2. Mensaje falso *"El cuerpo de la petición no es un JSON válido"* al validar (campos `int` primitivos ausentes en el DTO).
3. Rotación de las claves Cloudinary antiguas (quedaron expuestas en el `.vscode/launch.json` de un repo): el usuario ya creó la clave nueva `221195453545638`, escrita en `.env` y verificada contra la API real (usage/upload/destroy `200`).