# Guion del video (5 min) + Matriz de criterios

Parcial Pits360: **Firestore escrito desde la API Spring** + app Android (Room + Retrofit,
sin Firebase SDK) + Google Maps.

Duración máxima: **5:00**. Una sola toma, un solo dispositivo (emulador con Play Store para
Maps y modo avión). Antes de grabar:

- API Spring levantada (`mvnw.cmd spring-boot:run` con `.env` configurado).
- Emulador: la app apunta a `http://10.0.2.2:8080/api/`. Dispositivo físico: ajusta
  `RetrofitClient.resolveBaseUrl()` con la IP LAN de tu PC.
- Usa una cuenta registrada durante el video. Las cuentas sembradas usan `pits3601` en
  instalaciones nuevas; si tu Firestore ya tenía las antiguas, conservan `pits360` y el
  login de la app las rechaza por la regla de 8 caracteres.
- Si el mapa sale gris, la API key de Maps no coincide con el SHA-1 del keystore debug o
  falta habilitar *Maps SDK for Android*.

- App instalada, sesión cerrada.
- API Spring levantada (`mvnw.cmd spring-boot:run` con `.env` configurado).
- Consola de Firestore abierta en otra ventana, con la colección `vehiculos` vacía o
  conocida.
- El seeder ya sembró los 3 usuarios demo (`cliente@pits360.com` / `pits360`).

Reglas de grabación:

- No cortar entre pasos: cada criterio se demuestra con la app en primer plano.
- Mostrar la **consola de Firestore** al menos una vez por criterio 2, 3 y 4.
- No mostrar el JSON de cuenta de servicio ni la API key en pantalla.

---

## 0:00–0:25 — Criterio 1 (5%): Splash

1. Cerrar la app por completo (swipe en el reciente).
2. Abrirla desde el ícono.
3. **Decir:** "Criterio 1: la aplicación arranca con su pantalla de bienvenida durante
   dos segundos y medio y redirige al inicio de sesión."

**Qué se ve:** logo Pits360 con animación, luego el login. El splash dura 2.5 s, no 5 s.

## 0:25–1:30 — Criterio 2 (15%): Login, registro, recordar usuario

1. Escribir `correo-malo` y pulsar *Iniciar sesión*.
   **Decir:** "El correo debe tener formato de correo electrónico."
2. Corregir a `demo@pits360.com` y escribir `abc123` (6 caracteres).
   **Decir:** "La contraseña debe tener al menos 8 caracteres y ser alfanumérica."
3. Tocar *Registrarme*. Poner nombre `Carlos` (6 caracteres) y pulsar *Registrarme*.
   **Decir:** "El nombre completo debe tener al menos 7 caracteres."
4. Corregir: nombre `Carlos Méndez`, email `demo@pits360.com`, contraseña `pits360demo1`,
   confirmar `pits360demo1`, marcar términos y registrar.
5. En el login, activar el switch **"Recordar usuario"** e iniciar sesión.
6. Cerrar y reabrir la app: el email aparece precargado.
   **Decir:** "El usuario se recuerda con SharedPreferences; el switch guarda solo el correo."
7. Iniciar sesión y llegar al Home.
8. Cambiar a la ventana de Firestore y mostrar `usuarios/demo@pits360.com` con `nombre`,
   `email`, `rol` y `actualizadoEn`.
   **Decir:** "El registro se guarda en SQLite (Room) y el documento lo escribe la API en
   Firestore; la app nunca toca Firestore."

## 1:30–3:00 — Criterio 3 (40%): CRUD de vehículos

1. Home → **Garaje** → añadir vehículo: placa `P123-456`, marca `Toyota`, modelo `Corolla`,
   año `2020`, kilometraje `45000`. Guardar.
2. **Decir:** "Crear: se escribe en SQLite y la API lo escribe en Firestore; el estado queda
   Sincronizado."
3. Abrir el vehículo → **Editar** → kilometraje `52000` → Guardar.
4. **Decir:** "Actualizar: el mismo registro, actualizado en local y en la nube."
5. Volver a la ficha → **Eliminar** → confirmar.
6. **Decir:** "Eliminar: borrado lógico local y borrado del documento en Firestore."
7. Volver a crear el mismo vehículo para dejarlo en la demo.
8. Mostrar en Firestore la colección `vehiculos`: el documento con `placa`, `marca`,
   `modelo`, `anio`, `kilometraje` y `actualizadoEn` de servidor.

## 3:00–4:15 — Criterio 4 (25%): Offline y sincronización

1. Activar **modo avión** en el emulador.
2. Crear un vehículo nuevo (placa `OFF-001`) → aparece el aviso
   *"Guardado en base de datos local (Sin conexión). Sincronización pendiente."*
3. Editar `P123-456` y eliminar otro.
4. Ir a **Perfil** (cliente) → tarjeta de sincronización con `Pendientes: 3`.
5. **Decir:** "Sin internet todo se guarda en SQLite con estado pendiente. El perfil muestra
   cuántos registros faltan y reintenta la subida."
6. Desactivar el modo avión. Volver a entrar al perfil: el reintento de `onResume` ya sube
   lo pendiente.
7. Si aún quedan, pulsar **"Sincronizar datos pendientes con la nube"** → `Pendientes: 0`.
8. En Firestore: los documentos creados/editados aparecen y el eliminado ya no está.

## 4:15–5:00 — Criterio 5 (15%): Mapa

1. Home → menú lateral → **Mapa del proyecto**.
2. **Decir:** "Los talleres del proyecto se muestran como marcadores en el mapa de Google,
   con la cámara centrada y zoom."
3. Tocar un marcador para mostrar el nombre y la dirección.
4. Volver al Home → **Directorio** → abrir un taller → botón **"Ver en mapa"**: el mapa se
   abre centrado en ese taller.
5. Cerrar con: "Con esto quedan demostrados los cinco criterios."

---

## Checklist antes de subir el video

- [ ] Duración ≤ 5:00.
- [ ] Los 5 criterios aparecen y se nombran en voz alta.
- [ ] Se ve la consola de Firestore con `usuarios` y `vehiculos`.
- [ ] Se ve el contador de pendientes en Perfil antes y después de sincronizar.
- [ ] Se ve el mapa con al menos un marcador.
- [ ] No se muestra el JSON de cuenta de servicio ni la API key.
- [ ] Formato `.mp4` y subida a Campus por el enlace habilitado.

---

## Matriz de criterios del parcial

| # | Criterio (peso) | Ítems del plan que lo cubren | Evidencia verificable |
| :-- | :--- | :--- | :-- |
| 1 | Splash de bienvenida (5%) | 4.7 | Video: la app abre en el splash y a los ~2.5 s está en el login |
| 2 | Login + registro + guardar usuario + validaciones, datos en local y en la nube (15%) | 4.1, 4.2, 4.3, 4.4, 4.5, 4.6, 4.8 | Video: email inválido, password de 6, nombre de 6, registro OK, switch recordar, reapertura con email precargado. Consola Firestore: `usuarios/demo@pits360.com`. DB Inspector / `adb shell run-as com.dramos.pits360`: tabla `usuarios` con la fila |
| 3 | CRUD de una entidad en local y en la nube (40%) | 3.2, 3.3, 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7, 5.8 | Video: crear, listar, editar y eliminar un vehículo. Consola Firestore: colección `vehiculos` con el documento creado, actualizado y luego ausente. Room: fila con `estado_sincronizacion` visible |
| 4 | Sin internet: actualizar local y luego sincronizar (25%) | 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7 | Video: modo avión → crear/editar/eliminar → "Pendientes: N" → quitar modo avión → *Sincronizar* → "Pendientes: 0". Consola Firestore: documentos ya aplicados |
| 5 | Punto de referencia en un mapa de Google (15%) | 7.1, 7.2, 7.3, 7.4, 7.5, 7.6, 7.7, 7.8, 7.9 | Video: mapa con al menos 1 marcador de taller, cámara centrada con zoom, acceso desde el menú del Home y desde "Ver en mapa" del detalle del taller |

---

## Matriz de la rúbrica del proyecto (100 pts)

| # | Criterio (peso) | Ítems del plan que lo cubren | Evidencia verificable |
| :-- | :--- | :--- | :-- |
| A | **UI / UX (20)** | 4.2, 5.5, 5.7, 6.3, 7.3, 7.7 (más las 31 pantallas ya existentes) | Video: transiciones suaves, estados de sincronización visibles (pill, contador), tarjeta de perfil, mapa integrado con el design system |
| B | **Funcionalidad (40)** | 4.1–4.6 (auth+registro), 5.1–5.7 (CRUD vehículos), 6.1–6.6 (offline), 7.1–7.8 (mapa), 3.3 (seed) | Video: login/registro, CRUD completo, modo avión con sincronización, mapa. Consola Firestore con los documentos |
| C | **Web Services (25)** | 1.2–1.9 (FirebaseConfig, FirestoreRepository, 8 servicios), 2.1–2.4 (auth Firestore), 3.1–3.4 (talleres+seed), 3.6 (smoke test), 8.2 (vuelo) | `mvnw.cmd test` en verde; `GET /api/talleres` con `latitud`/`longitud`; login contra Firestore; documentos visibles en consola |
| D | **Seguridad (10)** | 1.2 (credencial por variable de entorno), 1.9 (JPA desactivado), 2.2 (BCrypt + 401/404/409), 1.8 (límites y tipos de adjunto), reglas Firestore `if false` | Sin secretos en el repo (`.gitignore`), reglas publicadas con `if false`, password nunca en texto plano (BCrypt en la API, SHA-256 local), 401 sin token |
| E | **Despliegue (5)** | 8.1 (build de API y app), 8.2 (vuelo), 8.5 (video), 0.5 (secretos fuera del repo) | `BUILD SUCCESSFUL` en los 3 comandos; `.mp4` subido; `.env` y `secrets.xml` ignorados |

---

## Notas para el revisor

- Los controladores **no se tocan**: ninguna tarea de este plan autoriza `controllers/*`.
- El código JPA **no se borra**: las 8 implementaciones viejas, `CustomUserDetailServices` y
  `DataSeeder` solo reciben `@Profile("jpa")`.
- Los 46 tests actuales deben seguir pasando sin cambios.
- No se añade Firebase SDK ni `google-services.json` a la app.
