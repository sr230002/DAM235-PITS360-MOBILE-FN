# Pits360 — Fase 2: Catálogo admin (plan de implementación)

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:subagent-driven-development. Los agentes NO commitean.
> **Depende de:** Fase 1 verificada (roles, modelo JPA, Room v8, imágenes base).

**Goal:** Que el admin cree y edite talleres, servicios, técnicos y horarios desde la app, con fotos en Cloudinary, y que la API calcule la disponibilidad real de cada taller.

**Architecture:** La API expone CRUD administrativo protegido con `hasRole('ADMIN')`, subida de foto por entidad y un calculador de disponibilidad puro. La app agrega formularios admin, sube fotos por multipart, guarda en Room y muestra las imágenes con `ImagenRemota`.

**Tech Stack:** Spring Boot 4.1.1/Java 21, Cloudinary, JPA. Android Java, Retrofit, Room v8, Coil 2.7.0.

**Spec:** `docs/superpowers/specs/2026-11-02-pits360-flujos-completos-design.md`

## Global Constraints

- Rama `p3`. Sin commit/push/checkout/stash.
- Android es Java. No nuevas dependencias.
- Fotos: jpeg/png/webp, máximo 5 MB, transformación `f_auto,q_auto,w_1200,c_limit`.
- No romper contratos existentes; campos nuevos aditivos.
- No tocar `.env` ni credenciales.

## Review Focus

1. Admin sin rol ADMIN recibe 403 en todos los endpoints nuevos.
2. Servicio con `tallerId` inexistente devuelve 400, no 500.
3. Horario con hora fin ≤ inicio o día fuera de 1–7 devuelve 400.
4. Disponibilidad no ofrece slots ocupados ni fuera de horario.
5. Foto >5 MB o tipo inválido devuelve 400 y no deja el registro corrupto.

---

### Task 1: Cloudinary optimizado + subida de foto de taller y servicio

**Files:**
- Modify: `src/main/java/com/ues/dam/pits360/utilities/CloudinaryService.java`
- Modify: `.../controllers/TalleresControllers.java`
- Modify: `.../controllers/ServiciosControllers.java`
- Modify: `.../services/TalleresServices.java`, `.../services/ServiciosServices.java`
- Modify: `.../implementations/TalleresServicesImpl.java`, `.../implementations/ServiciosServicesImpl.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/FotoCatalogoTest.java`

**Interfaces:**
- `String CloudinaryService.subirImagen(MultipartFile file, String carpeta)` → URL transformada.
- `Taller TalleresServices.subirFoto(String id, MultipartFile file)`.
- `Servicio ServiciosServices.subirFoto(String id, MultipartFile file)`.

- [ ] **Step 1: Transformación**

En `CloudinaryService`, al subir usa `ObjectUtils.asMap("folder", carpeta, "transformation", "f_auto,q_auto,w_1200,c_limit")` y guarda la `secure_url` devuelta.

- [ ] **Step 2: Endpoints**

`POST /talleres/{id}/foto` y `POST /servicios/{id}/foto`, `consumes = MULTIPART_FORM_DATA`, `@RequestParam("file") MultipartFile`. `@PreAuthorize("hasRole('ADMIN')")`. Devuelven la entidad con `fotoUrl`.

- [ ] **Step 3: Validación**

Rechaza vacío, >5 MB o content type fuera de jpeg/png/webp con `ApiException(400)`.

- [ ] **Step 4: Test**

Con Mockito: archivo válido → `fotoUrl` no nulo y `save` llamado; archivo >5MB → 400 y `save` nunca.

- [ ] **Step 5: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 2: CRUD de técnicos

**Files:**
- Create: `.../dtos/TecnicoRequest.java`
- Create: `.../dtos/TecnicoUpdateRequest.java`
- Modify: `.../controllers/UsuariosControllers.java`
- Modify: `.../services/UsuariosServices.java`
- Modify: `.../implementations/UsuariosServicesImpl.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/TecnicosServicesTest.java`

**Interfaces:**

```java
Usuario UsuariosServices.crearTecnico(TecnicoRequest request);
Usuario UsuariosServices.actualizarTecnico(String id, TecnicoUpdateRequest request);
```

`TecnicoRequest`: `nombre`, `email`, `password`, `telefono`, `tallerId` (todos String).
`TecnicoUpdateRequest`: `nombre`, `telefono`, `tallerId`, `password` (opcional).

- [ ] **Step 1: Test primero**

Email duplicado → 409; taller inexistente → 400; password corta → 400; alta válida → rol `tecnico`, password BCrypt, `tallerId` guardado. Edición sin password conserva el hash.

- [ ] **Step 2: Implementar**

`POST /usuarios/tecnicos` y `PUT /usuarios/{id}` con `@PreAuthorize("hasRole('ADMIN')")`. Reutiliza `PasswordEncoder` y `TallerRepository`.

- [ ] **Step 3: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 3: Horarios por taller

**Files:**
- Create: `.../dtos/HorarioRequest.java`
- Create: `.../services/HorarioServices.java`
- Create: `.../implementations/HorarioServicesImpl.java`
- Create: `.../controllers/HorariosControllers.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/HorarioServicesTest.java`

**Interfaces:**

```java
List<HorarioTaller> HorarioServices.listar(String tallerId);
List<HorarioTaller> HorarioServices.reemplazar(String tallerId, List<HorarioRequest> horarios);
```

`HorarioRequest`: `diaSemana` (Integer), `horaInicio` (String "HH:mm"), `horaFin` (String "HH:mm"), `activo` (Boolean).

- [ ] **Step 1: Test**

Día 0 u 8 → 400; `horaFin <= horaInicio` → 400; solapamiento del mismo día → 400; lista válida → borra e inserta con ids UUID, en una transacción.

- [ ] **Step 2: Implementar**

`GET /talleres/{id}/horarios` (autenticado) y `PUT /talleres/{id}/horarios` (`ADMIN`). El PUT es `@Transactional` y usa `deleteByTallerId` + `saveAll`.

- [ ] **Step 3: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 4: Disponibilidad

**Files:**
- Create: `.../dtos/SlotResponse.java`
- Create: `.../utilities/DisponibilidadCalculator.java`
- Create: `.../controllers/DisponibilidadController.java`
- Test: `src/test/java/com/ues/dam/pits360/utilities/DisponibilidadCalculatorTest.java`

**Interfaces:**

```java
record SlotResponse(String hora, boolean disponible) {}

List<SlotResponse> DisponibilidadCalculator.calcular(
    List<HorarioTaller> horarios,
    List<Cita> citasDelDia,
    int duracionMinutos,
    LocalDate fecha);
```

- [ ] **Step 1: Tests puros**

Horario 08:00–17:00 + servicio 60 min → 9 slots desde 08:00; cita 09:00–10:00 ocupa 09:00 y 09:30; sábado 08:00–12:00 → 4 slots; domingo sin horario → lista vacía; duración 180 → solo inicios con 3 h libres.

- [ ] **Step 2: Implementar**

Candidatos cada 30 min, desde `horaInicio` hasta `horaFin - duracion`. Se descartan los que solapan con citas `PROGRAMADA`/`CONFIRMADA`. Slots pasados si `fecha` es hoy se marcan `disponible=false`.

- [ ] **Step 3: Endpoint**

`GET /talleres/{id}/disponibilidad?fecha=YYYY-MM-DD&servicioId=` (autenticado). Sin `servicioId`, duración 60. Si el taller o servicio no existen → 404/400.

- [ ] **Step 4: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 5: App — capa de datos admin

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/data/api/Pits360Api.java`
- Modify: `.../data/api/ApiClient.java` (o el nombre real del cliente Retrofit)
- Create: `.../data/AdminCatalogoRepository.java`
- Create: `.../data/AdminCatalogoRepositoryImpl.java`
- Modify: `.../data/sync/SyncRepository.java`
- Test: `app/src/test/java/com/dramos/pits360/data/AdminCatalogoRepositoryTest.java`

**Interfaces:**

```java
void crearTaller(Taller taller, Callback<Taller> cb);
void actualizarTaller(String id, Taller taller, Callback<Taller> cb);
void subirFotoTaller(String id, File foto, Callback<Taller> cb);
void crearServicio(Servicio servicio, Callback<Servicio> cb);
void subirFotoServicio(String id, File foto, Callback<Servicio> cb);
void crearTecnico(Tecnico tecnico, Callback<Tecnico> cb);
void listarHorarios(String tallerId, Callback<List<Horario>> cb);
void guardarHorarios(String tallerId, List<Horario> horarios, Callback<List<Horario>> cb);
void disponibilidad(String tallerId, String fecha, String servicioId, Callback<List<Slot>> cb);
```

- [ ] **Step 1: DTOs y endpoints Retrofit** con los contratos de las Tasks 1–4.
- [ ] **Step 2: Repositorio** que llama la API y guarda el resultado en Room (`tallerDao`, `servicioDao`, `tecnicoDao`, `horarioDao`).
- [ ] **Step 3: Sync** agrega pull de horarios/técnicos por taller y servicios; sin push (escrituras online).
- [ ] **Step 4: Test** con un fake de `Pits360Api`: guardar horarios actualiza Room; error HTTP no borra lo local.

---

### Task 6: App — pantallas admin

**Files:**
- Create: `ui/admin/TallerFormFragment.java` + `res/layout/fragment_taller_form.xml`
- Create: `ui/admin/ServicioFormFragment.java` + `res/layout/fragment_servicio_form.xml`
- Create: `ui/admin/TecnicoFormFragment.java` + `res/layout/fragment_tecnico_form.xml`
- Create: `ui/admin/HorarioTallerFragment.java` + `res/layout/fragment_horario_taller.xml`
- Modify: `ui/admin/ConfiguracionFragment.java`
- Modify: `ui/admin/DashboardAdminFragment.java`
- Modify: `res/navigation/nav_graph.xml`
- Modify: `res/menu/drawer_cliente.xml` (si aplica)

**Interfaces:**
- Formularios con `EditText`/`Spinner`, botón Guardar, selector de foto (`ActivityResultContracts.PickVisualMedia`) y `ImagenRemota` para preview.
- `HorarioTallerFragment`: 7 filas con switch, `TimePicker` para inicio/fin; guarda el lote completo.
- `ConfiguracionFragment` deja de mostrar "Próximamente" y abre cada editor con el `tallerId` correspondiente.

- [ ] **Step 1: Layouts** con Material TextInputLayout, sin datos hardcodeados.
- [ ] **Step 2: Navegación** con `Bundle` `tallerId`/`servicioId` modo crear/editar.
- [ ] **Step 3: Validación local** (campos vacíos, precio > 0, duración > 0, hora fin > inicio) antes de llamar a la API.
- [ ] **Step 4: Estados** de carga (ProgressBar), error (Snackbar) y éxito (navegar atrás + refrescar lista).

---

### Task 7: Verificación de la fase

- [ ] **Step 1:** `.\mvnw.cmd test` y `.\gradlew.bat assembleDebug test` en verde.
- [ ] **Step 2:** Con el admin, crear un taller con foto, 2 servicios, 1 técnico y horarios L-V/Sáb.
- [ ] **Step 3:** Reiniciar la app y confirmar que los datos vienen de Neon (no de memoria).
- [ ] **Step 4:** `GET /talleres/{id}/disponibilidad` devuelve slots y ninguno cae dentro de una cita existente.
- [ ] **Step 5:** Verificar la URL de Cloudinary con `f_auto,q_auto,w_1200` y que la imagen carga en la app.
