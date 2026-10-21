# Plan — UX garaje, perfil, sesión y navegación

- Fecha: 21-10-2026 · Tamaño: L · Stack: Android Java (Room, Retrofit) + API Spring (Firestore)
- Estado: 🟡 En progreso

## Decisiones

- Edición de vehículo **inline** dentro de la card "Ficha Técnica". Sin modal.
- Eliminar con icono pequeño en la cabecera de la card, con confirmación.
- Kilometraje editable en la misma card.
- Foto del vehículo: copia local en `filesDir/fotos/` + URL remota. Offline guarda la local y encola la subida.
- Sesión: con "Recordar usuario" activo, el splash entra directo si el token existe; con el switch apagado se borra el token al cerrar sesión.
- Sincronización: WorkManager no permite menos de 15 min (`PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS`). Se mantiene 15 min y se dispara además al abrir la app y al recuperar red.
- Perfil: datos (nombre, teléfono, correo, ciudad) inline en la card; foto de perfil con Cloudinary (`CLIENTE_PERFIL`); cambio de contraseña en flujo aparte.
- Correo editable: si cambia, la API valida duplicado y devuelve token nuevo.
- Barra superior: hamburguesa en destinos principales (home, citas, talleres, perfil, mapa), back solo en detalles.

## Contratos

`PUT /api/perfil` body `{nombre, telefono, ciudad, email, passwordActual, passwordNueva}`
respuesta `{data:{id,nombre,email,rol,telefono,ciudad,fotoUrl}, token}`.

Room v7: `usuarios` + `telefono, ciudad, foto_url`; `vehiculos` + `foto_url, foto_local_path`.

## Lotes

- [ ] 1. API: campos de perfil + correo con token nuevo + tests + seeder.
- [ ] 2. Room v7 y repositorios (usuario y vehículo con foto local).
- [ ] 3. Sesión persistente, sincronización al recuperar red, toolbar y back del mapa.
- [ ] 4. Layouts UX: ficha técnica editable y perfil con avatar.
- [ ] 5. Lógica: edición inline del vehículo, foto local, perfil inline, cambio de clave.
- [ ] 6. Verificación en emulador.
