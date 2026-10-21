# Pits360 — Fase 1: Fundación (plan de implementación)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development para implementar tarea por tarea. Los pasos usan checkbox (`- [ ]`).
> **Excepción del repo:** los agentes NO commitean. Cada tarea termina con build/tests verdes y el diff queda en el working tree para que el usuario lo revise y commitee.

**Goal:** Dejar la base lista para los tres flujos: modelo de datos en Neon, API con rol aplicado desde la DB, semilla de los 3 usuarios con `Usuario2026$`, Room v8 con migración no destructiva, sin repositorios fake y con carga de imágenes Cloudinary (skeleton + fallback).

**Architecture:** Se amplía el modelo JPA con tres tablas nuevas (`horarios_taller`, `pagos`, `orden_eventos`) y columnas de relación. `JwtFilter` carga el usuario desde `usuarios` y publica authorities reales; los controllers restringen escritura con `@PreAuthorize` y filtran lecturas por dueño/rol. En Android, Room sube a v8 con `Migration(7, 8)`, se elimina `data/fake` y se agrega Coil con un helper de imagen con skeleton y fallback.

**Tech Stack:** Spring Boot 4.1.1, Java 21, JPA/Hibernate, PostgreSQL (Neon), JWT, Cloudinary. Android Java, AGP 9.2.1, minSdk 24, Room 2.6.1, Retrofit 2.9.0, Coil 2.7.0.

**Spec:** `docs/superpowers/specs/2026-11-02-pits360-flujos-completos-design.md`

## Estado de ejecución

| Task | Estado | Sesión |
|---|---|---|
| 1. Esquema Neon | hecho | orquestador |
| 2. Modelo JPA | hecho | ses_e62a72f5effeLWrmdCqEDFxi5i |
| 3. Roles y scoping | hecho | ses_e62a52ff2ffeJNxEBhJmiSnEw8 |
| 4. Seeder idempotente | hecho | ses_e62972fe5ffeB862hVubu31NwP |
| 5. Room v8 | hecho | ses_e62a72f5affekRHsDH5NnPTjte |
| 6. Fakes e imágenes | hecho | ses_e62a3becaffeX98Xd0prar55Xv |
| 7. Verificación | hecho | orquestador (2026-11-02) |

## Global Constraints

- Rama `p3` en ambos repos. Prohibido `git commit`, `push`, `checkout`, `stash`, `reset`.
- Android es **Java**, no Kotlin. Gradle sí es Kotlin DSL.
- No agregar dependencias salvo `io.coil-kt:coil:2.7.0` (y `room-testing` como test-only si se necesita).
- No borrar datos existentes en Neon. Todo cambio de esquema es aditivo o backfill.
- No tocar `.env` ni credenciales.
- No romper contratos existentes de la app: campos nuevos son aditivos.
- No dejar referencias a `com.dramos.pits360.data.fake` ni a `com.ues.dam.integration.firebase`.
- Comentarios y javadoc en español, estilo del repo.

## Review Focus

1. Un token de `cliente` contra un endpoint de admin debe devolver **403**, no 401 ni 500.
2. Un técnico sin taller asignado o sin órdenes debe ver listas vacías, no crash ni NPE.
3. La migración Room 7→8 sobre una instalación con datos no debe borrar vehículos, órdenes ni citas.
4. Una URL de imagen null, vacía o rota debe mostrar el fallback, nunca un hueco ni un crash.
5. Sync sin red o con API caída no debe vaciar Room ni dejar la UI en carga infinita.

---

### Task 1: Esquema y backfill en Neon

**Responsable:** orquestador (MCP Neon), no subagente.

**Files:** ninguno en repo. SQL aplicado sobre `pits360`.

**Interfaces:**
- Produce: columnas y tablas que las entidades JPA de la Task 2 esperan, con estos nombres exactos.

- [ ] **Step 1: Aplicar DDL aditivo**

```sql
ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS taller_id varchar(36);
ALTER TABLE talleres ADD COLUMN IF NOT EXISTS foto_url varchar(512);
ALTER TABLE talleres ADD COLUMN IF NOT EXISTS descripcion text;
ALTER TABLE talleres ADD COLUMN IF NOT EXISTS activo boolean NOT NULL DEFAULT true;
ALTER TABLE servicios ADD COLUMN IF NOT EXISTS taller_id varchar(36);
ALTER TABLE servicios ADD COLUMN IF NOT EXISTS foto_url varchar(512);
ALTER TABLE servicios ADD COLUMN IF NOT EXISTS activo boolean NOT NULL DEFAULT true;
ALTER TABLE vehiculos ADD COLUMN IF NOT EXISTS usuario_id varchar(36);
ALTER TABLE citas ADD COLUMN IF NOT EXISTS usuario_id varchar(36);
ALTER TABLE citas ADD COLUMN IF NOT EXISTS servicio_id varchar(36);
ALTER TABLE ordenes ADD COLUMN IF NOT EXISTS usuario_id varchar(36);
ALTER TABLE ordenes ADD COLUMN IF NOT EXISTS servicio_id varchar(36);

CREATE TABLE IF NOT EXISTS horarios_taller (
  id varchar(36) PRIMARY KEY,
  taller_id varchar(36) NOT NULL,
  dia_semana integer NOT NULL,
  hora_inicio time NOT NULL,
  hora_fin time NOT NULL,
  activo boolean NOT NULL DEFAULT true
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_horarios_taller_dia_inicio
  ON horarios_taller (taller_id, dia_semana, hora_inicio);

CREATE TABLE IF NOT EXISTS pagos (
  id varchar(36) PRIMARY KEY,
  orden_id varchar(36) NOT NULL,
  monto double precision NOT NULL,
  metodo varchar(20) NOT NULL,
  estado varchar(20) NOT NULL,
  referencia varchar(120),
  proveedor varchar(40),
  registrado_por varchar(36),
  fecha_pago timestamp NOT NULL
);

CREATE TABLE IF NOT EXISTS orden_eventos (
  id varchar(36) PRIMARY KEY,
  orden_id varchar(36) NOT NULL,
  estado varchar(30) NOT NULL,
  nota varchar(500),
  usuario_id varchar(36),
  fecha timestamp NOT NULL
);
```

- [ ] **Step 2: Backfill**

```sql
UPDATE usuarios SET taller_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1'
  WHERE email = 'tecnico@pits360.com' AND taller_id IS NULL;
UPDATE servicios SET taller_id = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1'
  WHERE taller_id IS NULL;
UPDATE vehiculos SET usuario_id = '11111111-1111-1111-1111-111111111111'
  WHERE usuario_id IS NULL;
UPDATE citas SET usuario_id = '11111111-1111-1111-1111-111111111111'
  WHERE usuario_id IS NULL;
UPDATE ordenes SET usuario_id = '11111111-1111-1111-1111-111111111111'
  WHERE usuario_id IS NULL;
UPDATE ordenes SET estado = 'RECIBIDA' WHERE estado = 'RECIBIDO';
UPDATE ordenes SET estado = 'FINALIZADA' WHERE estado = 'FINALIZADO';
UPDATE talleres SET activo = true WHERE activo IS NULL;
UPDATE servicios SET activo = true WHERE activo IS NULL;
```

- [ ] **Step 3: Verificar**

```sql
SELECT column_name FROM information_schema.columns
 WHERE table_name IN ('usuarios','talleres','servicios','vehiculos','citas','ordenes')
   AND column_name IN ('taller_id','foto_url','descripcion','activo','usuario_id','servicio_id')
 ORDER BY table_name, column_name;
SELECT count(*) FROM horarios_taller;
```

Esperado: aparecen las columnas; `horarios_taller` existe (vacía; la llena el seeder de la Task 4).

---

### Task 2: Modelo JPA y repositorios

**Files:**
- Modify: `src/main/java/com/ues/dam/pits360/entities/Usuario.java`
- Modify: `.../entities/Taller.java`
- Modify: `.../entities/Servicio.java`
- Modify: `.../entities/Vehiculo.java`
- Modify: `.../entities/Cita.java`
- Modify: `.../entities/Orden.java`
- Create: `.../entities/HorarioTaller.java`
- Create: `.../entities/Pago.java`
- Create: `.../entities/OrdenEvento.java`
- Create: `.../repositories/HorarioTallerRepository.java`
- Create: `.../repositories/PagoRepository.java`
- Create: `.../repositories/OrdenEventoRepository.java`
- Modify: `.../repositories/UsuarioRepository.java`
- Modify: `.../repositories/VehiculoRepository.java`
- Modify: `.../repositories/CitaRepository.java`
- Modify: `.../repositories/OrdenRepository.java`
- Modify: `.../repositories/ServicioRepository.java`
- Modify: `.../repositories/TallerRepository.java`

**Interfaces (Producto exacto):**

```java
// HorarioTaller (tabla horarios_taller)
String getId(); String getTallerId(); Integer getDiaSemana();
java.time.LocalTime getHoraInicio(); java.time.LocalTime getHoraFin(); Boolean getActivo();

// Pago (tabla pagos)
String getId(); String getOrdenId(); Double getMonto(); String getMetodo();
String getEstado(); String getReferencia(); String getProveedor();
String getRegistradoPor(); java.time.LocalDateTime getFechaPago();

// OrdenEvento (tabla orden_eventos)
String getId(); String getOrdenId(); String getEstado(); String getNota();
String getUsuarioId(); java.time.LocalDateTime getFecha();

// Repositorios
List<HorarioTaller> HorarioTallerRepository.findByTallerIdOrderByDiaSemanaAscHoraInicioAsc(String tallerId);
List<HorarioTaller> HorarioTallerRepository.findByTallerIdAndActivoTrueOrderByDiaSemanaAscHoraInicioAsc(String tallerId);
void HorarioTallerRepository.deleteByTallerId(String tallerId);
Optional<Pago> PagoRepository.findFirstByOrdenIdAndEstadoOrderByFechaPagoDesc(String ordenId, String estado);
List<Pago> PagoRepository.findByOrdenId(String ordenId);
List<OrdenEvento> OrdenEventoRepository.findByOrdenIdOrderByFechaAsc(String ordenId);
List<Usuario> UsuarioRepository.findByRolAndTallerId(String rol, String tallerId);
List<Vehiculo> VehiculoRepository.findByUsuarioId(String usuarioId);
List<Cita> CitaRepository.findByUsuarioId(String usuarioId);
List<Cita> CitaRepository.findByTallerIdAndFecha(String tallerId, String fecha);
List<Orden> OrdenRepository.findByUsuarioId(String usuarioId);
List<Orden> OrdenRepository.findByTallerId(String tallerId);
List<Servicio> ServicioRepository.findByTallerIdAndActivoTrue(String tallerId);
List<Taller> TallerRepository.findByActivoTrue();
```

- [ ] **Step 1: Agregar campos a las entidades existentes**

`Usuario`: `@Column(name = "taller_id", length = 36) private String tallerId;`
`Taller`: `fotoUrl` (512), `descripcion` (`@Column(columnDefinition = "text")`), `activo` (`Boolean`, `@Column(nullable = false)`).
`Servicio`: `tallerId` (36), `fotoUrl` (512), `activo` (Boolean, nullable=false).
`Vehiculo`: `usuarioId` (36).
`Cita`: `usuarioId` (36), `servicioId` (36).
`Orden`: `usuarioId` (36), `servicioId` (36).

- [ ] **Step 2: Crear las 3 entidades nuevas**

Sigue el estilo de `Taller.java`: Lombok `@Data @Builder @NoArgsConstructor @AllArgsConstructor`, `@Entity`, `@Table`, `@Id @Column(length = 36)`. Usa `LocalTime` para horas y `LocalDateTime` para fechas.

- [ ] **Step 3: Crear/ampliar repositorios**

Todas las firmas del bloque **Interfaces**, con javadoc de una línea en español.

- [ ] **Step 4: Verificar compilación**

Run: `.\mvnw.cmd -q -DskipTests compile`
Expected: exit 0.

---

### Task 3: Seguridad por rol y scoping de lecturas

**Files:**
- Create: `src/main/java/com/ues/dam/pits360/configs/RoleAuthorities.java`
- Modify: `.../configs/JwtFilter.java`
- Modify: `.../configs/SecurityConfig.java`
- Modify: `.../dtos/AuthResponse.java`
- Modify: `.../implementations/AuthServicesImpl.java`
- Modify: `.../services/AuthServices.java`
- Modify: `.../controllers/TalleresControllers.java`
- Modify: `.../controllers/ServiciosControllers.java`
- Modify: `.../controllers/UsuariosControllers.java`
- Modify: `.../controllers/VehiculosControllers.java`
- Modify: `.../controllers/CitasControllers.java`
- Modify: `.../controllers/OrdenesControllers.java`
- Modify: `.../implementations/VehiculosServicesImpl.java`
- Modify: `.../implementations/CitasServicesImpl.java`
- Modify: `.../implementations/OrdenesServicesImpl.java`
- Modify: `.../services/VehiculosServices.java`
- Modify: `.../services/CitasServices.java`
- Modify: `.../services/OrdenesServices.java`
- Test: `src/test/java/com/ues/dam/pits360/configs/RoleAuthoritiesTest.java`

**Interfaces (Producto exacto):**

```java
// RoleAuthorities
public static java.util.List<org.springframework.security.core.GrantedAuthority> desde(String rol);
// "cliente" -> ROLE_CLIENTE, "tecnico" -> ROLE_TECNICO, "admin" -> ROLE_ADMIN, otro -> List.of()

// AuthResponse: se agregan 4 campos al final del constructor
public AuthResponse(String token, String id, String nombre, String email, String rol,
                    String telefono, String ciudad, String fotoUrl, String tallerId);

// JwtFilter: publica authorities reales
new UsernamePasswordAuthenticationToken(email, null, RoleAuthorities.desde(usuario.getRol()));

// Scoping (mismo path HTTP, datos filtrados por rol)
List<Vehiculo> VehiculosServices.getAll(String email, String rol);
List<Cita> CitasServices.getAll(String estado, String email, String rol);
List<Orden> OrdenesServices.getAll(String email, String rol);
```

- [ ] **Step 1: Escribir el test de authorities**

```java
class RoleAuthoritiesTest {
    @Test void clienteEsRolCliente() {
        assertEquals(List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")),
                RoleAuthorities.desde("cliente"));
    }
    @Test void tecnicoYAdminMapean() {
        assertEquals("ROLE_TECNICO", RoleAuthorities.desde("tecnico").get(0).getAuthority());
        assertEquals("ROLE_ADMIN", RoleAuthorities.desde("admin").get(0).getAuthority());
    }
    @Test void rolDesconocidoNoDaAuthorities() {
        assertTrue(RoleAuthorities.desde("otro").isEmpty());
        assertTrue(RoleAuthorities.desde(null).isEmpty());
    }
}
```

- [ ] **Step 2: Correr el test y verlo fallar**

Run: `.\mvnw.cmd test -Dtest=RoleAuthoritiesTest`
Expected: FAIL por clase inexistente.

- [ ] **Step 3: Implementar `RoleAuthorities` y conectarlo**

`JwtFilter` recibe `UsuarioRepository` por constructor, busca por email en cada request y usa `RoleAuthorities.desde(usuario.getRol())`. Si no existe, responde 401 con el envelope actual.

- [ ] **Step 4: Activar method security y restringir escrituras**

`SecurityConfig`: `@EnableMethodSecurity`.
- `TalleresControllers` y `ServiciosControllers`: `@PreAuthorize("hasRole('ADMIN')")` en POST/PUT/DELETE.
- `UsuariosControllers`: `@PreAuthorize("hasRole('ADMIN')")` en `GET /usuarios` y `GET /usuarios/{id}` (el técnico obtiene su nombre desde `/auth/me`).
- `CitasControllers`: POST → `hasRole('CLIENTE')`; aprobar/rechazar/convertir/cancelar → `hasRole('ADMIN')`.
- `OrdenesControllers`: escritura → `hasRole('ADMIN')`; `GET /ordenes` filtra por rol en el servicio.
- `AdjuntosControllers`: POST/DELETE → autenticado con dueño del recurso (comportamiento actual del servicio).

- [ ] **Step 5: Ampliar `/auth/me` de forma aditiva**

`AuthServices.me` y `login`/`register` llenan los 4 campos nuevos. `PerfilController` no cambia.

- [ ] **Step 6: Scoping de lecturas**

- `VehiculosServicesImpl.getAll(email, rol)`: `cliente` → `findByUsuarioId(id del email)`; `admin`/`tecnico` → `findAll()`.
- `CitasServicesImpl.getAll(estado, email, rol)`: `cliente` → `findByUsuarioId`; `admin`/`tecnico` → filtro por estado existente.
- `OrdenesServicesImpl.getAll(email, rol)`: `cliente` → `findByUsuarioId`; `tecnico` → `findByTecnicoId`; `admin` → `findAll`.
- Los controllers resuelven `email` y `rol` del `SecurityContextHolder` y los pasan a los servicios.

- [ ] **Step 7: Correr tests**

Run: `.\mvnw.cmd test`
Expected: BUILD SUCCESS, 0 failures.

---

### Task 4: Seeder idempotente (passwords, técnico, horarios)

**Files:**
- Modify: `src/main/java/com/ues/dam/pits360/configs/DataSeeder.java`
- Modify: `.../repositories/HorarioTallerRepository.java` (si falta algún método)
- Test: `src/test/java/com/ues/dam/pits360/configs/DataSeederTest.java`

**Interfaces:**
- Produce: al arrancar, los 3 usuarios semilla existen con contraseña `Usuario2026$`, el técnico tiene `taller_id = TALLER_1`, y cada taller tiene horarios L-V 08:00–17:00 y Sábado 08:00–12:00.

- [ ] **Step 1: Test con mocks**

```java
@ExtendWith(MockitoExtension.class)
class DataSeederTest {
    @Mock UsuarioRepository usuarios;
    @Mock TallerRepository talleres;
    @Mock HorarioTallerRepository horarios;
    @Mock PasswordEncoder encoder;
    // resto de repos mockeados en el constructor

    @Test void actualizaPasswordSemillaSiNoCoincide() {
        Usuario admin = Usuario.builder().id("3333").email("admin@pits360.com")
                .rol("admin").passwordHash("viejo").build();
        when(usuarios.count()).thenReturn(3L);
        when(usuarios.findByEmail("admin@pits360.com")).thenReturn(Optional.of(admin));
        when(encoder.matches("Usuario2026$", "viejo")).thenReturn(false);
        when(encoder.encode("Usuario2026$")).thenReturn("nuevo");

        seeder.run(null);

        verify(usuarios).save(admin);
        assertEquals("nuevo", admin.getPasswordHash());
    }

    @Test void creaHorariosSoloSiElTallerNoTiene() {
        // findByTallerId -> vacío => saveAll con 6 filas por taller
        // findByTallerId -> con filas => nunca saveAll
    }
}
```

- [ ] **Step 2: Verlo fallar**

Run: `.\mvnw.cmd test -Dtest=DataSeederTest`
Expected: FAIL (el seeder actual retorna temprano si `count() > 0`).

- [ ] **Step 3: Implementar `ensureSeed()`**

Reemplaza el `return` temprano por una rutina idempotente:
1. Para cada email semilla: si no existe, créalo; si existe y `!encoder.matches("Usuario2026$", hash)`, actualiza el hash.
2. Fija `tecnico.tallerId = TALLER_1` si está null.
3. Para cada taller: si `horarios.findByTallerId(id)` está vacío, inserta 6 filas (días 1–5 `08:00–17:00`, día 6 `08:00–12:00`).
4. Mantén la creación del resto del seed solo cuando `usuarios.count() == 0`.

- [ ] **Step 4: Correr tests**

Run: `.\mvnw.cmd test`
Expected: BUILD SUCCESS.

---

### Task 5: Room v8 con migración no destructiva

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/data/db/AppDatabase.java`
- Modify: `.../data/entity/CitaEntity.java`
- Modify: `.../data/entity/OrdenEntity.java`
- Modify: `.../data/entity/ServicioEntity.java`
- Modify: `.../data/entity/TallerEntity.java`
- Modify: `.../data/entity/UserEntity.java`
- Create: `.../data/entity/HorarioEntity.java`
- Create: `.../data/entity/PagoEntity.java`
- Create: `.../data/entity/OrdenEventoEntity.java`
- Create: `.../data/entity/TecnicoEntity.java`
- Create: `.../data/dao/HorarioDao.java`
- Create: `.../data/dao/PagoDao.java`
- Create: `.../data/dao/OrdenEventoDao.java`
- Create: `.../data/dao/TecnicoDao.java`
- Test: `app/src/test/java/com/dramos/pits360/data/RoomMigrationTest.java`

**Interfaces:**

```java
// AppDatabase
static final int VERSION = 8;
static final Migration MIGRATION_7_8 = new Migration(7, 8) { ... };

// HorarioEntity: id PK, tallerId, diaSemana, horaInicio "HH:mm", horaFin "HH:mm", activo
// PagoEntity: id PK, ordenId, monto, metodo, estado, referencia, fechaPago (ISO string)
// OrdenEventoEntity: id PK, ordenId, estado, nota, usuarioId, fecha (ISO string)
// TecnicoEntity: id PK, nombre, email, telefono, tallerId

// DAOs: observeAll() LiveData<List<T>>, getAll(), insertAll(List<T>), deleteAll()
```

- [ ] **Step 1: Escribir el test de migración**

```java
@RunWith(RobolectricTestRunner.class)
class RoomMigrationTest {
    @Test void migraDeV7AV8SinPerderVehiculos() {
        // 1. Abre SQLite crudo en un archivo temporal y crea las tablas v7 mínimas
        //    (vehiculos, ordenes, citas, talleres, servicios, usuarios) con una fila de vehículo.
        // 2. Abre Room con databaseBuilder(...).addMigrations(AppDatabase.MIGRATION_7_8).
        // 3. Asserta que el vehículo sigue ahí y que las columnas nuevas existen.
    }
}
```

- [ ] **Step 2: Verlo fallar**

Run: `.\gradlew.bat test --tests "com.dramos.pits360.data.RoomMigrationTest"`
Expected: FAIL.

- [ ] **Step 3: Implementar migración y entidades**

SQL de `MIGRATION_7_8`:
```sql
ALTER TABLE citas ADD COLUMN usuario_id TEXT
ALTER TABLE citas ADD COLUMN servicio_id TEXT
ALTER TABLE ordenes ADD COLUMN usuario_id TEXT
ALTER TABLE ordenes ADD COLUMN servicio_id TEXT
ALTER TABLE servicios ADD COLUMN taller_id TEXT
ALTER TABLE servicios ADD COLUMN foto_url TEXT
ALTER TABLE servicios ADD COLUMN activo INTEGER NOT NULL DEFAULT 1
ALTER TABLE talleres ADD COLUMN foto_url TEXT
ALTER TABLE talleres ADD COLUMN descripcion TEXT
ALTER TABLE talleres ADD COLUMN activo INTEGER NOT NULL DEFAULT 1
CREATE TABLE IF NOT EXISTS horarios (id TEXT PRIMARY KEY NOT NULL, taller_id TEXT NOT NULL, dia_semana INTEGER NOT NULL, hora_inicio TEXT NOT NULL, hora_fin TEXT NOT NULL, activo INTEGER NOT NULL)
CREATE TABLE IF NOT EXISTS pagos (id TEXT PRIMARY KEY NOT NULL, orden_id TEXT NOT NULL, monto REAL NOT NULL, metodo TEXT NOT NULL, estado TEXT NOT NULL, referencia TEXT, fecha_pago TEXT NOT NULL)
CREATE TABLE IF NOT EXISTS orden_eventos (id TEXT PRIMARY KEY NOT NULL, orden_id TEXT NOT NULL, estado TEXT NOT NULL, nota TEXT, usuario_id TEXT, fecha TEXT NOT NULL)
CREATE TABLE IF NOT EXISTS tecnicos (id TEXT PRIMARY KEY NOT NULL, nombre TEXT NOT NULL, email TEXT NOT NULL, telefono TEXT, taller_id TEXT)
```

- [ ] **Step 4: Subir versión y registrar la migración**

`AppDatabase`: `version = 8`, `addMigrations(MIGRATION_7_8)`, conservar `fallbackToDestructiveMigration()` solo como último recurso (no borrar la línea si ya existe, pero la migración debe aplicarse primero).

- [ ] **Step 5: Correr test y build**

Run: `.\gradlew.bat test --tests "com.dramos.pits360.data.RoomMigrationTest"`
Expected: PASS.

---

### Task 6: Fakes fuera, roles en la app y base de imágenes

**Files:**
- Delete: `app/src/main/java/com/dramos/pits360/data/fake/` (6 archivos)
- Modify: `app/src/main/java/com/dramos/pits360/ui/cliente/MapFragment.java`
- Modify: `app/src/main/java/com/dramos/pits360/ui/auth/SplashFragment.java`
- Modify: `app/src/main/java/com/dramos/pits360/ui/role/RoleFragment.java`
- Modify: `app/build.gradle.kts`
- Modify: `gradle/libs.versions.toml`
- Create: `app/src/main/java/com/dramos/pits360/ui/widget/ImagenRemota.java`
- Create: `app/src/main/res/drawable/img_fallback.xml`
- Create: `app/src/main/res/drawable/bg_skeleton.xml`

**Interfaces:**

```java
// ImagenRemota (Java, estático)
public static void cargar(ImageView view, String url, @DrawableRes int fallbackRes);
// - url null/blank -> fallback inmediato
// - mientras carga -> fondo skeleton con animación alfa
// - error -> fallback
```

- [ ] **Step 1: Agregar Coil**

`libs.versions.toml`: `coil = "2.7.0"` y `coil = { group = "io.coil-kt", name = "coil", version.ref = "coil" }`.
`app/build.gradle.kts`: `implementation(libs.coil)`.

- [ ] **Step 2: Crear helper y drawables**

`ImagenRemota.cargar` usa `ImageView.load(url) { crossfade(true); placeholder(bg_skeleton); error(fallbackRes) }` y cancela la animación al terminar. El skeleton es un `ColorDrawable` con `ValueAnimator` de alpha 0.4→1.0 en bucle.

- [ ] **Step 3: Eliminar fakes y su uso**

Borrar `data/fake/`. En `MapFragment`, reemplazar `FakeTallerRepository.seed()` por la carga normal desde `TallerRepositoryImpl` y el sync existente. Verificar que no queden imports.

- [ ] **Step 4: Revalidar rol**

`SplashFragment` ya llama `/auth/me`; confirmar que guarda `rol`, `telefono`, `ciudad`, `fotoUrl` y `tallerId` desde la respuesta y que `RoleFragment` enruta con ese rol. Si el rol cambia en la DB, el próximo arranque lo refleja.

- [ ] **Step 5: Verificar**

```powershell
cd C:\Users\david\LocalData\GitHub\SR23002\DAM235-PROYECTO
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

Expected: BUILD SUCCESS. Además, búsqueda sin resultados:

```powershell
Select-String -Path (Get-ChildItem -Recurse app/src/main/java -Filter *.java) -Pattern "data.fake"
```

---

### Task 7: Verificación de la fase

- [ ] **Step 1: Build API y tests**

Run: `.\mvnw.cmd clean test`
Expected: BUILD SUCCESS, 0 failures.

- [ ] **Step 2: Smoke de roles contra Neon**

Arranca la API y ejecuta:

```powershell
# login de los 3 usuarios con Usuario2026$
$admin   = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType application/json -Body '{"email":"admin@pits360.com","password":"Usuario2026$"}'
$tecnico = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType application/json -Body '{"email":"tecnico@pits360.com","password":"Usuario2026$"}'
$cliente = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType application/json -Body '{"email":"cliente@pits360.com","password":"Usuario2026$"}'

# cliente NO puede listar usuarios (403)
try { Invoke-RestMethod -Uri http://localhost:8080/api/usuarios -Headers @{Authorization="Bearer $($cliente.data.token)"} } catch { $_.Exception.Response.StatusCode.value__ }
```

Esperado: 3 logins 200 con su `rol`; el intento del cliente devuelve `403`.

- [ ] **Step 3: Build app**

Run: `.\gradlew.bat assembleDebug test`
Expected: BUILD SUCCESS.

- [ ] **Step 4: Reportar**

Archivos modificados, comandos y resultados, y riesgos abiertos. Sin commit.

---

## Fuera de esta fase (planes siguientes)

- **Fase 2:** CRUD admin de talleres/servicios/técnicos/horarios, fotos Cloudinary, disponibilidad.
- **Fase 3:** flujo cliente con slots reales y reserva.
- **Fase 4:** convertir cita, asignar técnico, avance, pago, cierre y tracking.
- **Fase 5:** E2E en emulador, skeleton/fallback en todas las pantallas y pulido.
