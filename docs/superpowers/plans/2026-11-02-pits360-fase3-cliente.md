# Pits360 — Fase 3: Flujo cliente (plan de implementación)

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:subagent-driven-development. Los agentes NO commitean.
> **Depende de:** Fase 2 (catálogo admin, horarios y disponibilidad).

**Goal:** Que el cliente vea talleres y servicios reales, elija un slot libre y agende una cita que llegue al admin.

**Architecture:** La API crea citas con dueño y servicio tomados del JWT/body validado, rechaza dobles reservas y valida que el vehículo sea del cliente. La app arranca la reserva desde el detalle del taller, pide disponibilidad al servidor, confirma y guarda en Room para uso offline.

**Tech Stack:** Spring Boot 4.1.1/Java 21, JPA. Android Java, Retrofit, Room v8, Navigation 2.7.7.

**Spec:** `docs/superpowers/specs/2026-11-02-pits360-flujos-completos-design.md`

## Global Constraints

- Rama `p3`. Sin commit/push/checkout/stash.
- Android Java. Sin dependencias nuevas.
- El cliente solo opera sobre sus vehículos y sus citas.
- Los slots ocupados no se muestran como disponibles.
- Escrituras requieren red; la UI debe mostrar error claro sin conexión.

## Review Focus

1. Cita con vehículo de otro cliente → 403, no se crea.
2. Dos clientes intentan el mismo slot a la vez → el segundo recibe 409.
3. Servicio que no pertenece al taller elegido → 400.
4. Fecha/hora pasada → 400.
5. App sin red al confirmar → mensaje claro y no queda cita fantasma local.

---

### Task 1: API — creación de cita validada

**Files:**
- Modify: `src/main/java/com/ues/dam/pits360/dtos/` (DTO de cita si hace falta)
- Modify: `.../services/CitasServices.java`
- Modify: `.../implementations/CitasServicesImpl.java`
- Modify: `.../controllers/CitasControllers.java`
- Modify: `.../repositories/CitaRepository.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/CitasServicesImplTest.java`

**Interfaces:**

```java
Cita CitasServices.crear(Cita cita, String email, String rol);
boolean CitaRepository.existsByTallerIdAndFechaAndHoraAndEstadoIn(
    String tallerId, String fecha, String hora, Collection<String> estados);
```

- [ ] **Step 1: Tests**

- Cliente crea cita con su vehículo → `usuarioId` del JWT, estado `PROGRAMADA`, `servicioId` guardado.
- Vehículo de otro usuario → 403.
- Taller o servicio inexistente → 404.
- Servicio con `tallerId` distinto al de la cita → 400.
- Slot ya ocupado (`PROGRAMADA`/`CONFIRMADA`) → 409.
- Fecha/hora anterior a ahora → 400.
- Admin no puede crear cita (403 por `@PreAuthorize`).

- [ ] **Step 2: Implementar**

En `crear`: resolver usuario por email; validar vehículo (`findById` + dueño), taller, servicio y pertenencia; validar formato `yyyy-MM-dd` y `HH:mm`; comprobar solape con `existsBy...`; set `usuarioId` del JWT, `estado=PROGRAMADA`; guardar. La validación de slot debe ser consistente con `DisponibilidadCalculator`.

- [ ] **Step 3: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 2: App — repositorio de citas y disponibilidad

**Files:**
- Modify: `app/src/main/java/com/dramos/pits360/data/api/Pits360Api.java`
- Modify: `.../data/CitaRepositoryImpl.java`
- Modify: `.../data/ServicioRepositoryImpl.java`
- Modify: `.../data/TallerRepositoryImpl.java`
- Modify: `.../data/sync/SyncRepository.java`
- Create: `.../data/DisponibilidadRepository.java` + `...Impl.java`
- Test: `app/src/test/java/com/dramos/pits360/data/DisponibilidadRepositoryTest.java`

**Interfaces:**

```java
void disponibilidad(String tallerId, String fecha, String servicioId,
                    Callback<List<Slot>> cb);
void crear(Cita cita, Callback<Cita> cb); // ya existe: adaptar al nuevo body
void serviciosPorTaller(String tallerId, Callback<List<Servicio>> cb);
```

- [ ] **Step 1:** endpoints Retrofit nuevos y DTO `Slot {hora, disponible}`.
- [ ] **Step 2:** `crear` envía `servicioId` y `usuarioId` no se envía (lo pone el servidor).
- [ ] **Step 3:** sync pull de citas ya existe; asegura que el pull no borra citas locales pendientes.
- [ ] **Step 4:** test con fake API: disponibilidad mapea slots; error HTTP devuelve error y no toca Room.

---

### Task 3: App — flujo de reserva

**Files:**
- Modify: `ui/cliente/DetalleTallerFragment.java`
- Modify: `ui/cliente/ReservaPaso1Fragment.java`
- Modify: `ui/cliente/ReservaPaso2Fragment.java`
- Modify: `ui/cliente/ReservaPaso3Fragment.java`
- Modify: `ui/cliente/viewmodel/ReservaViewModel.java`
- Modify: `res/navigation/nav_graph.xml`
- Test: `app/src/test/java/com/dramos/pits360/ui/cliente/ReservaViewModelTest.java` (si el ViewModel es testeable sin Android)

**Interfaces:**
- `ReservaViewModel` recibe `tallerId` y `servicioId` como `SavedStateHandle`/args.
- Paso 1: vehículo propio + fecha (`DatePickerDialog`, mínimo hoy).
- Paso 2: slots desde `DisponibilidadRepository`; los `disponible=false` se muestran deshabilitados.
- Paso 3: resumen taller/servicio/vehículo/fecha/hora/precio y botón Confirmar.

- [ ] **Step 1:** eliminar `HORARIOS`, `HORA_LLENA`, `HORA_SELECCIONADA` hardcodeados.
- [ ] **Step 2:** cargar servicios del taller (no lista global) y arrancar la reserva desde `DetalleTallerFragment` con `tallerId` + `servicioId`.
- [ ] **Step 3:** confirmar cita con la API; en éxito guardar en Room y navegar a `misOrdenes` con mensaje.
- [ ] **Step 4:** estados de carga y error; sin red → Snackbar "Sin conexión" y no navegar.

---

### Task 4: Verificación de la fase

- [ ] **Step 1:** `.\mvnw.cmd test` y `.\gradlew.bat assembleDebug test` verdes.
- [ ] **Step 2:** con el cliente, ver talleres y servicios reales (los creados en Fase 2).
- [ ] **Step 3:** agendar una cita en un slot libre; confirmar que desaparece de la disponibilidad.
- [ ] **Step 4:** intentar el mismo slot desde otro cliente/curl → 409.
- [ ] **Step 5:** el admin ve la cita en `/citas`.
