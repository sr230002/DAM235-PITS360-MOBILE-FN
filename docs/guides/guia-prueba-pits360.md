# Pits360 — Guía de prueba para el tutor

Aplicación Android con tres roles (**Cliente**, **Administrador**, **Técnico**) y una API REST desplegada en AWS. La app consume la API por HTTPS/HTTP y guarda datos localmente (Room) para funcionar con caché.

| Componente | Dónde |
|---|---|
| App Android (APK) | `Pits360.apk` (escritorio / adjunto) |
| API REST | `http://pits360.us-east-1.elasticbeanstalk.com/api` |
| Base de datos | Neon (PostgreSQL) |
| Imágenes | Cloudinary |

![Login](assets/01-login.png)

---

## 1. Instalación

1. Copia `Pits360.apk` al teléfono (WhatsApp, Drive, cable).
2. Abre el archivo y acepta **“Instalar apps desconocidas”** para la app de origen.
3. Requiere **internet** (la API está en AWS; no necesita la PC del desarrollador).
4. La app abre en el **login**. Las cuentas demo están abajo.

---

## 2. Usuarios demo

| Rol | Usuario | Contraseña | Alcance |
|---|---|---|---|
| Cliente | `cliente@pits360.com` | `Usuario2026$` | Sus vehículos, citas y órdenes |
| Admin de taller | `spartan@pits360.com` | `Usuario2026$` | Solo **Spartan Motors** (taller, citas, órdenes, técnicos, servicios) |
| Super Admin | `admin.global@pits360.com` | `Usuario2026$` | **Todos** los talleres + “Administración global” |
| Técnico | `tec.sonsonate@pits360.com` | `Usuario2026$` | Solo las OT de su taller (Pits Sonsonate) |

> `spartan` es el ejemplo de **admin scoped**: solo debe ver información de *Spartan Motors*. Si la API desplegada aún no tiene el scoping, verá todo (ver nota final).
>
> La base de datos se dejó **limpia** (sin citas, órdenes ni evidencias de prueba): los catálogos demo se mantienen.

---

## 2.1 Recorrido secuencial recomendado (hazlo en este orden)

Este es el camino completo para demostrar el sistema desde cero.

### Paso 1 — Super Admin crea el taller
1. Entra con `admin.global@pits360.com`.
2. Drawer → **Administración global** → pestaña **Talleres** → **Nuevo taller**.
3. Completa nombre, ciudad, dirección, teléfono y elige la **ubicación en el mapa**.
4. Guarda. El taller aparece en la lista.
   ![Administración global — Talleres](assets/16-admin-global.png)

### Paso 2 — Super Admin crea el administrador del taller
1. En la misma pantalla, pestaña **Usuarios** → **Nuevo usuario**.
2. Nombre, email, contraseña, teléfono → **Rol: Administrador** → **Taller** (el recién creado).
3. Guarda. Ese admin solo verá su taller.
   ![Nuevo usuario / staff](assets/19-nuevo-usuario-staff.png)
   ![Usuarios de la plataforma](assets/17-admin-global-usuarios.png)

### Paso 3 — El admin del taller configura su taller
1. Cierra sesión y entra con el admin creado (o con `spartan@pits360.com`).
2. **Configuración del taller** → datos, foto y **ubicación** (mapa).
   ![Configuración del taller](assets/10-config-taller.png)
   ![Selector de ubicación](assets/18-mapa-ubicacion.png)
3. **Horarios**: activa los días y ajusta horas (selector Material 12 h).
   ![Horarios](assets/06-horarios.png)
   ![Selector de hora](assets/07-picker-hora.png)

### Paso 4 — El admin crea servicios
1. Drawer → **Catálogo** → **Agregar Servicio**.
2. Nombre, categoría del catálogo, descripción, precio, duración y foto.
   ![Catálogo](assets/09-catalogo-fotos.png)
   ![Formulario de servicio](assets/05-form-servicio.png)

### Paso 5 — El admin crea el/los técnicos
1. Drawer → **Técnicos** → **Nuevo técnico** (o Configuración → Técnicos).
2. Nombre, email, contraseña, teléfono y **taller** (obligatorio).
3. Guarda. El técnico queda ligado al taller.
   ![Formulario de técnico](assets/13-form-tecnico.png)

### Paso 6 — Cliente: registrar vehículo
1. Cierra sesión y entra como `cliente@pits360.com` (o crea una cuenta).
2. **Garaje → Agregar vehículo**. Marca/modelo se pueden escribir si no están en la lista; VIN opcional con botón de copiar.

### Paso 7 — Cliente: agendar cita
1. Elige vehículo y **taller** en el paso 1.
   ![Reserva paso 1](assets/20-reserva-paso1.png)
2. Elige fecha y hora; el día actual se carga solo.
   ![Reserva paso 2](assets/21-reserva-paso2.png)
3. Revisa el resumen, escribe notas, **acepta la política** y confirma.
   ![Reserva paso 3](assets/22-reserva-paso3.png)
   ![Política de cancelación](assets/23-reserva-paso3-politica.png)

### Paso 8 — Admin: aprobar y convertir en OT
1. Entra como admin del taller → **Solicitudes**.
2. **Aprobar** la cita (pasa a Confirmada).
3. **Convertir en OT** → elige el técnico → se crea la OT **Asignada**.
   ![Detalle de OT](assets/04-ot-admin-detalle.png)

### Paso 9 — Técnico: ejecutar el trabajo
1. Entra como `tec.sonsonate@pits360.com`.
2. **Iniciar** la OT (En proceso), **Guardar nota** y subir **evidencias con comentario**.
3. **Terminar** la OT.
   ![Notas y evidencias](assets/08-tecnico-notas-evidencias.png)

### Paso 10 — Admin: cobrar y cerrar
1. En la OT: **Registrar pago** (Terminada → Pagada) y **Cerrar orden** (Pagada → Finalizada).
2. Probar **Cancelar orden** en otra OT (motivo + confirmación).
3. Verificar que una OT terminada ya **no permite cambiar técnico**.

### Paso 11 — Cliente: seguimiento
1. **Mis citas**: pestañas Citas/Órdenes, filtros por placa/estado, “Ver orden →”.
   ![Mis citas: pestañas y filtros](assets/15-mis-citas-tabs.png)
2. Detalle: timeline, notas y **Evidencias del servicio**.
   ![Timeline](assets/11-timeline-ot-cliente.png)
3. En el vehículo: **Descargar ficha técnica PDF**.

---

## 3. Flujo Cliente

1. **Login** → Home con resumen del vehículo, próximas citas y accesos rápidos.
2. **Garaje → Agregar vehículo**
   - Marca/modelo: catálogo de sugerencias; **se puede escribir una marca o modelo que no esté** (ej. *Bajaj Qute*).
   - Placa con formato salvadoreño, VIN opcional (puedes **copiar** el VIN con el icono).
   - Si un campo está mal, la app te lleva al primer error y avisa por snackbar.
3. **Agendar cita**
   - Elige vehículo → **elige taller** (selector) → servicio → fecha y hora (el día actual se carga solo; spinner mientras consulta).
   - Paso 3: resumen de costos, notas opcionales y **aceptar la política** (obligatorio para confirmar).
   - Al confirmar, la cita queda **Programada**.
4. **Mis citas / Mi actividad** (`Citas` en la barra inferior)
   - Pestañas **Citas** y **Órdenes** con contador.
   - Filtro por **placa** y por **estado** (chips).
   - Una cita **Convertida** muestra el enlace **“Ver orden →”**: salta a la pestaña Órdenes.
   ![Mis citas: pestañas y filtros](assets/15-mis-citas-tabs.png)
5. **Detalle de cita** → estado real, taller, servicio, OT asociada y **línea de tiempo**.
6. **Seguimiento de la OT**: línea de tiempo con estados, notas del técnico y **Evidencias del servicio** (fotos con comentario; tocar abre la imagen).
7. **Vehículo → “Descargar ficha técnica PDF”**: genera un PDF con datos del vehículo e historial; se guarda en Descargas y se puede abrir/compartir.
8. **Perfil**: foto, nombre/teléfono/ciudad, contraseña y **Cerrar sesión** (siempre al final).

![Cita detalle](assets/12-cita-detalle.png)
![Timeline del cliente](assets/11-timeline-cliente.png)

---

## 4. Flujo Administrador de taller (`spartan`)

Alcance: **solo su taller** (Spartan Motors). No puede crear talleres ni ver datos de otros talleres.

1. **Dashboard**: OTs pendientes, citas de hoy, alertas, ingresos.
   ![Dashboard](assets/02-admin-dashboard.png)
2. **Solicitudes** (citas de clientes)
   - **Aprobar** → pasa de *Programada* a *Confirmada* (los botones desaparecen: no se puede re-aprobar).
   - **Convertir en OT** → exige elegir un **técnico** del taller; crea la orden en estado **Asignada** (10%).
   - Regla mostrada en pantalla: “Aprobar confirma la cita. Convertir en OT abre la orden y requiere técnico”.
3. **Órdenes**
   - Filtros por estado: Todas, Recibido, Asignada, En proceso, Finalizadas, Entregadas; orden por fecha descendente.
   - Detalle de OT: datos del cliente/vehículo, técnico, progreso, repuestos/mano de obra, línea de tiempo.
   - **Asignar/Reasignar técnico**: permitido en *Recibida*, *Asignada* y *En proceso*. Al reasignar en proceso, **no baja el avance**.
   - **Registrar pago** (cuando está *Terminada*) y **Cerrar orden** (cuando está *Pagada*), con estado “Procesando…” para evitar dobles clics.
   - **Cancelar orden**: hoja inferior con aviso irreversible, motivo opcional (máx. 200) y botón destructivo con carga.
   - Una OT **Terminada/Finalizada/Cancelada** ya **no permite cambiar técnico**.
   ![Detalle OT admin](assets/04-ot-admin-detalle.png)
4. **Catálogo**: alta/edición de servicios con **foto** (miniatura en la lista), categoría de catálogo, precio y duración.
   ![Catálogo](assets/09-catalogo-fotos.png)
   ![Formulario de servicio](assets/05-form-servicio.png)
5. **Configuración del taller**
   - Datos del taller y **foto**.
   - **Ubicación en mapa**: “Elegir en el mapa” (marcador arrastrable + dirección aproximada); ya no se escriben lat/lon a mano.
     ![Selector de ubicación](assets/18-mapa-ubicacion.png)
   - **Horarios** por día, con selector de hora Material (12 h).
   - **Técnicos**: listar, editar, crear.
   ![Configuración](assets/10-config-taller.png)
   ![Horarios](assets/06-horarios.png)
   ![Selector de hora](assets/07-picker-hora.png)
6. **Mi Perfil**: nombre, foto, contraseña, cerrar sesión.
7. **Drawer**: Dashboard, Solicitudes, Órdenes, Catálogo, Configuración del taller, Mi Perfil, Tema, Cerrar sesión.

---

## 5. Flujo Super Admin (`admin.global`)

Todo lo del admin de taller **más**:

1. **Administración global** (drawer, solo visible para super admin)
   - **Talleres**: lista de todos, editar, **Nuevo taller** (incluye ubicación en mapa).
   - **Usuarios**: lista de admins y técnicos con su taller; buscar/filtrar; editar rol y taller.
   - **Nuevo staff**: crear **Administrador** o **Técnico** y ligarlo a un taller (obligatorio).
2. Es el único que puede **crear talleres** y **conceder rol admin**.
3. También puede ver citas, órdenes y técnicos de todos los talleres.

Flujo recomendado para demostrar:
1. Crear un taller nuevo (con ubicación en mapa).
2. Crear un **Administrador** ligado a ese taller.
3. Crear un **Técnico** ligado al taller.
4. Cerrar sesión, entrar con el nuevo admin: solo debe ver su taller.

![Administración global — Talleres](assets/16-admin-global.png)
![Administración global — Usuarios](assets/17-admin-global-usuarios.png)
![Selector de talleres](assets/03-selector-talleres.png)

---

## 6. Flujo Técnico (`tec.sonsonate`)

1. **Órdenes**: solo las OT asignadas a él. Filtros de estado fijos (no se pierden al hacer scroll) y selección única.
2. Abrir OT:
   - Si está **Asignada** → “Iniciar” pasa a **En proceso**.
   - Si está **En proceso** → “Terminar” pasa a **Terminada** (botón centrado).
   - **Notas**: escribir y pulsar **Guardar nota** (con estado “Guardando…”).
   - **Evidencias**: subir fotos con **comentario** (máx. 150); se pueden añadir varias durante el servicio.
   - En **Terminada o posterior** la OT queda en solo lectura (no notas ni fotos).
3. **Perfil**: foto, nombre/teléfono/ciudad, contraseña, cerrar sesión.
4. Barra inferior: **Órdenes** y **Perfil** (sin pestaña duplicada).

![Notas y evidencias del técnico](assets/08-tecnico-notas-evidencias.png)
![Perfil del técnico](assets/14-tecnico-perfil.png)
![Formulario de técnico (admin)](assets/13-form-tecnico.png)

---

## 7. Estados del sistema

**Cita:** `PROGRAMADA → CONFIRMADA → CONVERTIDA` (o `CANCELADA`)
**Orden de Trabajo:** `RECIBIDA → ASIGNADA → EN_PROCESO → TERMINADA → PAGADA → FINALIZADA` (o `CANCELADA`)

Reglas clave:
- **Aprobar** ≠ **Convertir en OT**. Aprobar solo confirma la cita; convertir crea la OT y **requiere técnico**.
- La cita muestra el **estado real de la OT** (ej. “Técnico asignado”, “Terminada”), no solo “Convertida”.
- Reasignar técnico solo hasta **En proceso**; después queda bloqueado.
- Notas/evidencias solo en **Asignada** y **En proceso**.

---

## 8. Guion de prueba (checklist)

1. Instalar APK y entrar como **cliente**.
2. Agregar un vehículo con marca no listada (texto libre) y copiar el VIN.
3. Agendar cita: elegir taller, fecha/hora, aceptar política y confirmar.
4. Entrar como **spartan**: aprobar la cita y convertirla en OT eligiendo un técnico.
5. Entrar como **técnico**: iniciar OT, guardar nota, subir una foto con comentario y terminar.
6. Volver al **cliente**: ver el estado real en Mis citas, el timeline y las evidencias; descargar la ficha PDF.
7. Como **spartan**: registrar pago, cerrar la OT e intentar cambiar técnico (debe bloquearse).
8. Como **admin.global**: crear taller, crear un admin/técnico ligado y verificar el scoping con `spartan`.

---

## 9. Notas y limitaciones

- El entorno de AWS sirve HTTP; para producción se recomienda HTTPS (ACM + Load Balancer/CloudFront).
- El filtro **“Esperando repuestos”** está en la UI, pero ese estado aún no existe en la API: muestra vacío hasta agregarlo en backend.
- Si una foto de perfil supera 6 MB, la app usa iniciales como respaldo.
- El APK es de **debug** (instalable, con logs); para entrega formal se puede generar un release firmado.
- La primera petición tras inactividad en Neon puede tardar unos segundos (auto-suspensión del plan gratuito).
