# Pits360 — Fase 4: Operación, cobro y tracking (plan de implementación)

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:subagent-driven-development. Los agentes NO commitean.
> **Depende de:** Fase 3 (cita creada por el cliente).

**Goal:** Completar el ciclo real: el admin convierte la cita en orden, asigna técnico; el técnico avanza hasta terminar; el admin cobra en efectivo/transferencia y cierra; el cliente ve el tracking.

**Architecture:** Un servicio de workflow centraliza la máquina de estados de la orden y escribe un evento por transición. Los endpoints de operación viven en controllers separados y protegidos por rol. La app refleja los estados en las tres pantallas y cachea eventos/pagos en Room.

**Tech Stack:** Spring Boot 4.1.1/Java 21, JPA. Android Java, Retrofit, Room v8.

**Spec:** `docs/superpowers/specs/2026-11-02-pits360-flujos-completos-design.md`

## Global Constraints

- Rama `p3`. Sin commit/push/checkout/stash.
- Android Java. Sin dependencias nuevas.
- Estados de orden: `RECIBIDA → ASIGNADA → EN_PROCESO → TERMINADA → PAGADA → FINALIZADA`; `CANCELADA` antes de `PAGADA`.
- No se cierra una orden sin pago `PAGADO`.
- Cada transición escribe `orden_eventos` con el usuario que la ejecutó.
- El técnico solo opera sus órdenes; el cliente solo lee las suyas.

## Review Focus

1. Técnico A intenta avanzar una orden de técnico B → 403.
2. Cerrar una orden sin pago → 409.
3. Pago duplicado sobre la misma orden → 409, no dos filas.
4. Transición inválida (p. ej. RECIBIDA → FINALIZADA) → 409 con el estado actual.
5. Cliente ve el tracking en orden cronológico y sin datos de otros.

---

### Task 1: Workflow de orden y eventos

**Files:**
- Create: `.../utilities/OrdenEstado.java` (enum o constantes)
- Create: `.../services/OrdenWorkflowServices.java`
- Create: `.../implementations/OrdenWorkflowServicesImpl.java`
- Create: `.../dtos/AvanceRequest.java` (`estado`, `nota`)
- Create: `.../dtos/AsignarTecnicoRequest.java` (`tecnicoId`)
- Create: `.../dtos/CancelarRequest.java` (`nota` opcional)
- Modify: `.../controllers/OrdenesControllers.java`
- Modify: `.../repositories/OrdenRepository.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/OrdenWorkflowTest.java`

**Interfaces:**

```java
Orden OrdenWorkflowServices.asignarTecnico(String ordenId, String tecnicoId, String emailAdmin);
Orden OrdenWorkflowServices.avanzar(String ordenId, String estado, String nota, String email, String rol);
void OrdenWorkflowServices.cancelar(String ordenId, String nota, String emailAdmin);
List<OrdenEvento> OrdenEventoRepository.findByOrdenIdOrderByFechaAsc(String ordenId);
int OrdenWorkflowServices.avanceDe(String estado); // 0,10,50,90,95,100
```

- [ ] **Step 1: Tests de la máquina de estados**

- `RECIBIDA + asignarTecnico(tecnico rol tecnico)` → `ASIGNADA`, evento con admin.
- Técnico asignado: `EN_PROCESO`, luego `TERMINADA`; otro técnico → 403.
- `TERMINADA + cerrar` sin pago → 409.
- `avanzar` con estado desconocido o salto inválido → 409.
- `cancelar` en `PAGADA` → 409; en `EN_PROCESO` → `CANCELADA`.

- [ ] **Step 2: Implementar**

`OrdenWorkflowServicesImpl` recibe `OrdenRepository`, `OrdenEventoRepository`, `UsuarioRepository`, `TallerRepository`. Valida transición, rol y pertenencia, set `avance = avanceDe(estado)`, guarda orden y evento (`UUID`, `LocalDateTime.now()`).

- [ ] **Step 3: Endpoints**

- `POST /ordenes/{id}/asignar-tecnico` (`ADMIN`)
- `POST /ordenes/{id}/avance` (`TECNICO` asignado o `ADMIN`)
- `POST /ordenes/{id}/cancelar` (`ADMIN`)
- `GET /ordenes/{id}/eventos` (dueño/técnico/admin)
- `GET /ordenes?estado=&tallerId=&tecnicoId=&clienteId=` (`ADMIN`; el resto usa su scoping existente)

- [ ] **Step 4: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 2: Conversión de cita y pago

**Files:**
- Modify: `.../implementations/CitasServicesImpl.java`
- Create: `.../dtos/PagoRequest.java` (`metodo`, `monto`, `referencia`)
- Create: `.../services/PagoServices.java`
- Create: `.../implementations/PagoServicesImpl.java`
- Modify: `.../controllers/OrdenesControllers.java`
- Modify: `.../repositories/PagoRepository.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/PagoServicesTest.java`
- Test: `src/test/java/com/ues/dam/pits360/implementations/ConversionCitaTest.java`

**Interfaces:**

```java
Orden PagoServices.registrarPago(String ordenId, PagoRequest request, String emailAdmin);
Orden PagoServices.cerrar(String ordenId, String emailAdmin);
```

- [ ] **Step 1: Convertir cita**

`POST /citas/{id}/convertir` (`ADMIN`): exige cita `PROGRAMADA`/`CONFIRMADA`; crea orden `RECIBIDA` con `usuarioId=cita.usuarioId`, `servicioId`, `tallerId`, `vehiculoId`, `citaId`, `total=servicio.precio` (0 si null), `numero=ORD-{año}-{secuencial 4}`, `avance=0`, `fecha=hoy`; marca cita `CONVERTIDA`; escribe evento. Si ya fue convertida → 409.

- [ ] **Step 2: Pago**

- Exige orden `TERMINADA`; si no → 409.
- `metodo` ∈ `EFECTIVO|TRANSFERENCIA`; `monto > 0`; transferencia exige `referencia`.
- Crea `Pago` `PAGADO` con `registradoPor=admin`, `fechaPago=now`; pasa la orden a `PAGADA`; evento.
- Pago duplicado → 409.

- [ ] **Step 3: Cierre**

`POST /ordenes/{id}/cerrar` (`ADMIN`): exige `PAGADA` y un pago `PAGADO`; pasa a `FINALIZADA`, `avance=100`, evento.

- [ ] **Step 4: Tests**

Conversión con/sin servicio; doble conversión; pago válido, monto 0, transferencia sin referencia, pago duplicado; cierre sin pago y cierre válido.

- [ ] **Step 5: Verificar**

`.\mvnw.cmd test` → BUILD SUCCESS.

---

### Task 3: App admin — asignar, cobrar, cerrar

**Files:**
- Modify: `ui/admin/DetalleOtAdminFragment.java`
- Modify: `ui/admin/PagoSheetFragment.java`
- Modify: `ui/admin/SolicitudesFragment.java`
- Modify: `ui/admin/OrdenesAdminFragment.java`
- Create: `.../data/OrdenWorkflowRepository.java` + `Impl`
- Modify: `.../data/api/Pits360Api.java`
- Modify: `res/navigation/nav_graph.xml`
- Test: `app/src/test/java/com/dramos/pits360/data/OrdenWorkflowRepositoryTest.java`

**Interfaces:**

```java
void asignarTecnico(String ordenId, String tecnicoId, Callback<Orden> cb);
void avanzar(String ordenId, String estado, String nota, Callback<Orden> cb);
void pagar(String ordenId, String metodo, double monto, String referencia, Callback<Orden> cb);
void cerrar(String ordenId, Callback<Orden> cb);
void eventos(String ordenId, Callback<List<OrdenEvento>> cb);
void tecnicosPorTaller(String tallerId, Callback<List<Tecnico>> cb);
```

- [ ] **Step 1:** `DetalleOtAdminFragment` carga la orden real; elimina `TOTAL_OT` y `TECNICOS`; spinner de técnicos desde API; botones visibles según estado; timeline de eventos.
- [ ] **Step 2:** `PagoSheetFragment` con monto precargado (total de la orden), radio efectivo/transferencia, campo referencia condicional, validación y llamada real.
- [ ] **Step 3:** `SolicitudesFragment`: convertir cita y refrescar; `OrdenesAdminFragment`: filtros y estados reales; fab "Nueva OT" navega a solicitudes (sin Snackbar "Próximamente").
- [ ] **Step 4:** guardar orden/eventos/pago en Room y refrescar la lista.

---

### Task 4: App técnico — avanzar y terminar

**Files:**
- Modify: `ui/tecnico/TecnicoOrdenesFragment.java`
- Modify: `ui/tecnico/TecnicoDetalleOtFragment.java`
- Modify: `ui/tecnico/adapter/TecnicoOrdenAdapter.java`
- Modify: `res/layout/fragment_tecnico_detalle_ot.xml`
- Test: cubierto por `OrdenWorkflowRepositoryTest`.

- [ ] **Step 1:** lista solo órdenes del técnico autenticado (scoping del servidor).
- [ ] **Step 2:** botones "Iniciar" (`EN_PROCESO`) y "Terminar" (`TERMINADA`), con nota opcional; deshabilitados si el estado no lo permite.
- [ ] **Step 3:** timeline y datos reales del vehículo/cliente/servicio; sin checklist hardcodeado.
- [ ] **Step 4:** refresco tras cada acción y manejo de 403/409 con Snackbar.

---

### Task 5: App cliente — tracking

**Files:**
- Modify: `ui/cliente/DetalleOtClienteFragment.java`
- Modify: `ui/cliente/adapter/OrdenAdapter.java`
- Modify: `ui/cliente/MisOrdenesFragment.java`
- Modify: `res/layout/fragment_detalle_ot_cliente.xml`

- [ ] **Step 1:** eliminar `FICHA_BLUEPRINT`; usar orden real y eventos.
- [ ] **Step 2:** timeline con estado, fecha y nota; chip de estado actual; total y método de pago si existe.
- [ ] **Step 3:** refresco al volver a la pantalla y desde el botón Sincronizar.

---

### Task 6: Sync de eventos y pagos

**Files:**
- Modify: `data/sync/SyncRepository.java`
- Modify: `data/sync/SyncWorker.java` (sin cambiar el intervalo)

- [ ] **Step 1:** pull de `GET /ordenes/{id}/eventos` para las órdenes locales.
- [ ] **Step 2:** pull de pagos por orden (o incluirlos en el detalle de la orden).
- [ ] **Step 3:** no borrar eventos locales si la API falla.

---

### Task 7: Verificación de la fase

- [ ] **Step 1:** `.\mvnw.cmd test` y `.\gradlew.bat assembleDebug test` verdes.
- [ ] **Step 2:** flujo completo con curl/BD: cita → convertir → asignar → avanzar → terminar → pagar → cerrar.
- [ ] **Step 3:** en la app, recorrer el mismo flujo con admin, técnico y cliente.
- [ ] **Step 4:** confirmar que el cliente ve el timeline y que no puede cobrar ni cerrar (403).
