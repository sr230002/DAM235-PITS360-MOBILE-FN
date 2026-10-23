# Task F6.2 — REST + JWT

## Qué es esto

Fase final Pits360. Implementar Retrofit + OkHttp + JWT interceptor.

## Requisitos exactos

### API interface en `data/api/`
- `Pits360Api` — login, register, getVehiculos, getOrdenes, getCitas, getTalleres, getServicios
- `LoginRequest`, `LoginResponse` DTOs
- `AuthInterceptor` — agrega JWT token a requests

### Repository actualizado
- `AuthRepositoryImpl` — usa API REST
- `VehiculoRepositoryImpl` — usa API REST + Room cache

### Retrofit setup en `data/api/`
- `RetrofitClient` — singleton con OkHttp + AuthInterceptor

## Restricciones

- No editar `DAM235-PITS360`
- Base URL configurable (por ahora mock/localhost)
- JWT interceptor

## Reporte

`docs/superpowers/sdd/pits360-full-build/reports/task-f6-2-report.md`
