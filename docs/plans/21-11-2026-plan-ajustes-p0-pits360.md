# Plan: Ajustes P0 auditoría Pits360 (seguridad + higiene + quemados)
- Fecha: 21-11-2026 · Tamaño: L · Stack: Spring Boot 4.1.1 (Java 21, Maven) + Android (Java, AGP 9.2.1) · Spec: `docs/audits/21-11-2026-auditoria-qa-pits360.md` (fuente de hallazgos)
- Estado global: ✅ Completado (10/10) · Agentes usados en esta fase: 3 (backend-coder, patcher ×2 rondas, reviewer) · Modelo: opencode-go/deepseek-v4.1-flash
- Permiso del usuario: ajustes autorizados, incluidos backend y modificaciones de BD.

## Tablero (DAG)
| ID | Tarea | Agente | Archivos | Deps | Estado |
|---|---|---|---|---|---|
| A0 | Probes: crear técnico vía API (admin) + PUT rol (promover admin) + borrar OFF-001 de Neon | orquestador | — | - | hecho |
| A1 | API: forgot-password sin clave en respuesta + sin enumeración + endpoint admin reset + tests | backend-coder | AuthServicesImpl, AuthController, AuthControllerTest | A0 | hecho | ses_dfef8be69ffedNxcngxgGX09jC |
| A2 | API: /adjuntos dueño + envelope ApiResponse + categorías ADMIN hasRole + tests | backend-coder | AdjuntosControllers, AdjuntoServicesImpl, (AdjuntoCategoria), tests | A0 | hecho | ses_dfef8be69ffedNxcngxgGX09jC |
| A3 | API: PUT /usuarios/{id} acepta rol (promover admin) | backend-coder | UsuariosServices/DTO + test | A0 | hecho | ses_dfef8be69ffedNxcngxgGX09jC |
| A4 | App: password prefs (recordar solo email) + night tokens + bg_skeleton + quemados + higiene api-key-maps | patcher | LoginFragment, PerfilClienteFragment, values-night/colors.xml, bg_skeleton.xml, reserva paso2/3, strings.xml, .gitignore | - | hecho | ses_dfef8be65ffeWaV2vWG9QyAR3c |
| A5 | Validación API: `.\mvnw.cmd test` verde | validator | — | A1,A2,A3 | hecho | backend-coder: 210/210 · smoke HTTP confirma en vivo |
| A6 | Validación App: `.\gradlew.bat assembleDebug test` verde | validator | — | A4 | hecho | patcher: 36/36 + assembleDebug · smoke UI confirma en vivo |
| A7 | Smoke E2E en emulador: forgot sin clave, adjuntos 403 cruzado, login 3 roles, técnicos creados visibles | orquestador (MCP) | — | A5,A6 | hecho | ver log: 9/9 HTTP + UI |
| A8 | Revisión final del diff completo | reviewer | — | A7 | hecho | ses_dfee734c1ffe3GYwIV16uKX9JX (ronda 1) + fixes round 2 en ambos agentes |
| A9 | Docs: re-baseline auditoria-requisitos + ESTADO-ACTUAL (password, RBAC real) | orquestador | docs/** | A8 | hecho | RE-BASELINE 21-11 + §9 ESTADO-ACTUAL |

## Supuestos y decisiones
- forgot-password SIN mailer real: la clave temporal NO se devuelve al cliente; se agrega `POST /usuarios/{id}/reset-password` SOLO admin (devuelve clave temporal — fluye detrás de auth admin). Enumeración neutralizada (misma respuesta exista o no el email).
- Técnico: `POST /usuarios/tecnicos` (admin) ya existe — se usa y documenta; App sin UI de creación (YAGNI mantenido).
- Admin: si `PUT /usuarios/{id}` no acepta `rol`, se habilita en el DTO (solo admin) → promover técnico/cliente a admin es operación de admin.
- `api-key-maps`: se borra del repo y la clave va a `local.properties`; **rotarla en GCP queda en manos del usuario** (no puedo desde aquí).
- OFF-001 (dato de prueba de la auditoría) se borra de Neon (permiso concedido). App del emulador se reinstalará con datos limpios en A7.
- Sin nuevas dependencias. Tests afectados se actualizan (AuthControllerTest hoy ASEVERA la clave temporal).

## Verificación final
- [x] mvnw test verde (214/214) · [x] gradlew assembleDebug+test verde (36/36) · [x] smoke E2E OK (HTTP 9/9 + UI + re-smoke fixes 4/4) · [x] reviewer (ronda 1 CAMBIOS REQUERIDOS → ronda 2 aplicada) · [x] docs actualizados

## Registro (log)
- 21-11-2026 · inicio · plan creado; probes A0 en curso
- 21-11-2026 · A0 hecho · OFF-001 borrado de Neon (8 vehículos) · técnico de prueba creado vía API: `POST /usuarios/tecnicos` exige `tallerId` (400 sin él) → `tec.qa@pits360.com` creado OK · PUT /usuarios/{id} IGNORA `rol` (no se puede promover hoy) → A3 lo habilita · API relanzada (se había cerrado en limpieza de servicios)
- 21-11-2026 · backend-coder (A1/A2/A3) + patcher (A4) despachados en paralelo (repos distintos)
- 21-11-2026 · A1/A2/A3 hechos · `mvnw test` 210/210 verde (+15) · forgot-password 200 genérico sin clave + `POST /usuarios/{id}/reset-password` (admin) · IDOR adjuntos cerrado (dueño/técnico asignado/admin; ADMIN_* solo admin; envelope ya lo hacía ResponseWrapperAdvice — sin cambio de forma, sin regresión app) · PUT acepta `rol` (TecnicoUpdateRequest + validación cliente|tecnico|admin) · hallazgos extra: timing de BCrypt ≈ enumeración residual (documentado, no cerrado por DoS), PUT rol=tecnico sin tallerId exigido
- 21-11-2026 · coordinación: patcher recibió A4-bis — `AuthRepositoryImpl.recuperarPassword` leía `data.passwordTemporal` (ahora `{}`) → mostrar mensaje genérico del backend y borrar rama 404
- 21-11-2026 · A4 hecho · `assembleDebug` + `test` 36/36 verde · password solo-email con purga en 2 fragments (Login + PerfilCliente, causa raíz compartida) · 7 tokens night añadidos con contraste WCAG calculado (+2 status_warning para chips) · skeleton `@color/bg_subtle` · desglose $30/$15 borrado (filas completas), `~%d min` dinámico con `servicio.duracion`, "tus vehículos" · api-key-maps borrada, .gitignore:16 · docs: password real + ADR-6 no vigente · pendiente: rotar clave Maps (usuario), A4-bis no incluido en entrega 1 → re-despachado
- 21-11-2026 · A4-bis hecho · app consume `message` del envelope en Snackbar (verificado en vivo: "Si el correo existe, recibirás instrucciones..."), sin lectura de `passwordTemporal`, sin rama 404, DTO limpiado; 36/36 verde
- 21-11-2026 · A7 smoke E2E · HTTP 9/9: forgot 200 sin clave ni enumeración (respuesta idéntica exista o no el email) · técnico→adjuntos ajenos **403** (antes 200) · dueño 200 · admin 200 · PUT rol promueve a admin y revierte · `POST /usuarios/{id}/reset-password` devuelve clave temporal y **loguea OK** · gotcha: forgot rota la clave → usar cuenta sacrificable (`tec.qa`), demos intactas · UI: Snackbar ✓ · "Recordar usuario": email precargado + password vacía ✓ · pull limpio 8 vehículos · screenshots 09/10 dark nuevos · probe categoría ADMIN vía HTTP dio 415 (multipart, no llega al servicio) → cubierto por tests unitarios
- 21-11-2026 · A8 reviewer: CAMBIOS REQUERIDOS, 0 bloqueantes · 3 importantes API/app + sugerencias · re-despachados a los mismos agentes (fixes round 2)
- 21-11-2026 · fixes app hechos · chip "Mantenimiento sugerido" · `google-services.json` a .gitignore (usuario debe `git rm --cached`) · strings huérfanas fuera · a11y del diálogo · formato · **FIX-4 rechazado correctamente**: `lo_horarios` está en uso (`DetalleTallerFragment.java:145-155`) — el reviewer se equivocó; borrarlo habría roto el horario real del taller · 36/36 verde
- 21-11-2026 · fixes API hechos · `soloAdmin()` cubre `APP_*` (+test) · `DataSeeder` sin re-forzado de passwords (+tests) · `forgot-password` = no-op seguro (no toca BD/hash/BCrypt; tests verify) · `listarPorVehiculo` inexistente → 404 · DELETE de orden: técnico asignado ya no borra evidencia (solo dueño/admin) · newline EOF · **214/214 verde**
- 21-11-2026 · smoke final post-fixes 4/4: demos loguean tras restart (seeder no re-fuerza) · forgot NO rota (temp de reset sigue válida tras forgot) · 404 inexistente · respuesta idéntica email inexistente · plan COMPLETADO
- 21-11-2026 · reviewer ronda 3: **APROBADO (cierre)**, 0 bloqueantes · micro-fixes 🟢 aplicados: newlines (UsuariosServices, AdjuntoServicesImplTest), log de reset sin PII (email fuera de logs), guard `existsById` antes de sembrar horarios (+3 tests), constante muerta fuera · **215/215 verde** · servicios cerrados (API, emulador, daemons) · FIN DE FASE
