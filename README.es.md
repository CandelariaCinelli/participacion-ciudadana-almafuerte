# AlmaVota

**Plataforma de participación ciudadana**: las personas consultan propuestas y debates, emiten un voto privado único y comentan. La administración verifica cuentas y modera; el auditor revisa resultados agregados y su consistencia.

> Proyecto de portfolio con datos de demostración. No certificado para uso real ni electoral.
> English: [README.md](./README.md) · Detalle técnico: [docs/DETALLE_TECNICO.md](./docs/DETALLE_TECNICO.md)

## Capturas

<p align="center">
  <img src="docs/media/capturas/PortalCiudadano.png" alt="Portal ciudadano: propuestas y debates" width="48%">
  <img src="docs/media/capturas/InicioSesion.png" alt="Inicio de sesión ciudadano" width="48%">
</p>

## Problema

Participar en decisiones comunitarias suele ser disperso y poco verificable. AlmaVota reúne propuestas, debates y votación en un único sistema, separando **quién participó** de **qué votó**, con roles, verificación de identidad y auditoría.

## Funcionalidades

- **Ciudadanos**: registro, verificación por la administración, propuestas y debates, votación única, comentarios.
- **Administración**: verificación de cuentas, gestión de propuestas y debates, moderación.
- **Auditoría**: resultados agregados y comprobación de consistencia entre participaciones y votos.
- **App móvil** (Expo): consulta de propuestas, favoritos locales y votación.

## Arquitectura

```mermaid
flowchart LR
    CIU[Portal ciudadano] --> API
    ADM[Portal administrador] --> API
    AUD[Portal auditor] --> API
    MOV[App móvil Expo] --> API
    API[API Spring Boot 4 · Java 21<br/>JWT · roles · Flyway] --> DB[(PostgreSQL 17)]
```

| Capa | Tecnologías |
|---|---|
| Backend | Spring Boot 4.0.6, Java 21, Spring Security, JPA, Flyway, JWT |
| Portales | React 19, TypeScript 6, Vite 8 |
| Móvil | Expo 58, React Native 0.88 |
| Pruebas | JUnit 5, Testcontainers, Vitest, Testing Library, Playwright |
| Entrega | Docker Compose, nginx, GitHub Actions |

## Calidad

- **384 pruebas automatizadas** aprobadas en las últimas ejecuciones registradas: backend (293), portales y móvil (34), E2E con stack real (24) y E2E con API simulada (33).
- **90,8 %** de cobertura de líneas en los servicios del backend.
- **Concurrencia**: votación con bloqueo pesimista y restricciones únicas, probada con PostgreSQL real y 25 votantes simultáneos.
- **SOLID**: inyección por constructor en toda la capa de producción.

Detalle, criterios y comandos: [docs/DETALLE_TECNICO.md](./docs/DETALLE_TECNICO.md).

## Instalación rápida

Requisito: Docker con Compose v2.

```bash
cp .env.example .env        # reemplazar los secretos de demostración
docker compose up -d --build --wait
```

| Servicio | URL |
|---|---|
| API | http://localhost:8080 |
| Portal ciudadano | http://localhost:5174 |
| Portal administrador | http://localhost:5173 |
| Portal auditor | http://localhost:5175 |

## Limitaciones

- El anonimato no es criptográfico: el orden de inserción permite correlación. Hay una tabla legada con el vínculo ciudadano–opción (retirada propuesta, pendiente).
- Los workflows de CI están definidos **pero no se han ejecutado todavía en GitHub**.
- La app móvil no se ha probado en dispositivo físico.
- No hay evaluación WCAG completa ni de seguridad externa.

## Autoría y licencia

**Proyecto académico grupal.** AlmaVota fue desarrollado originalmente como proyecto final colaborativo de la Tecnicatura Superior en Desarrollo de Software (2026). El diseño y la implementación originales corresponden al equipo académico: [LISTA DE INTEGRANTES ORIGINALES: pendiente de confirmar].

**Profesionalización (portfolio).** Tras completar el proyecto académico, Candelaria Cinelli continuó su mejora técnica con asistencia de IA: arquitectura y principios SOLID, seguridad y validación del backend, pruebas automatizadas y cobertura, concurrencia con PostgreSQL, clientes web y móvil, Docker, CI/CD y documentación técnica.

Esta publicación cuenta con el permiso del equipo original.

**Licencia.** No se concede una licencia open source general sobre el código. Los derechos de autor permanecen en sus titulares. Las licencias de terceros siguen vigentes, por ejemplo [AppMovil/LICENSE](./AppMovil/LICENSE) (MIT, plantilla de Expo).

## Estructura

`Backend/` · `Frontend/` (administración, ciudadano, auditor) · `AppMovil/` · `e2e/` y `e2e-real/` · `docs/` · `.github/workflows/`
