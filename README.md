# AlmaVota

**Civic participation platform**: citizens review proposals and debates, cast a private one-time vote, and comment. Administrators verify accounts and moderate content; auditors review aggregate results and their consistency.

> Portfolio project with demonstration data. Not certified for real or electoral use.
> Español: [README.es.md](./README.es.md) · Technical detail: [docs/DETALLE_TECNICO.md](./docs/DETALLE_TECNICO.md)

## Screenshots

<p align="center">
  <img src="docs/media/capturas/PortalCiudadano.png" alt="Citizen portal: proposals and debates" width="48%">
  <img src="docs/media/capturas/InicioSesion.png" alt="Citizen sign-in" width="48%">
</p>

## Problem

Community decisions are often scattered and hard to verify. AlmaVota brings proposals, debates and voting into one system that **separates who participated from what was voted**, with roles, identity verification and auditing.

## Features

- **Citizens**: registration, administrator verification, proposals and debates, single vote, comments.
- **Administration**: account verification, proposal and debate management, moderation.
- **Auditing**: aggregate results and a participation-versus-vote consistency check.
- **Mobile app** (Expo): proposal list, local favorites, voting.

## Architecture

```mermaid
flowchart LR
    CIU[Citizen portal] --> API
    ADM[Admin portal] --> API
    AUD[Auditor portal] --> API
    MOV[Expo mobile app] --> API
    API[Spring Boot 4 · Java 21<br/>JWT · roles · Flyway] --> DB[(PostgreSQL 17)]
```

| Layer | Technologies |
|---|---|
| Backend | Spring Boot 4.0.6, Java 21, Spring Security, JPA, Flyway, JWT |
| Web portals | React 19, TypeScript 6, Vite 8 |
| Mobile | Expo 58, React Native 0.88 |
| Testing | JUnit 5, Testcontainers, Vitest, Testing Library, Playwright |
| Delivery | Docker Compose, nginx, GitHub Actions |

## Quality

- **384 automated tests** passing in the latest recorded runs: backend (293), web and mobile (34), real-stack E2E (24), mocked-API E2E (33).
- **90.8 %** line coverage in backend services.
- **Concurrency**: pessimistic locking and unique constraints, tested against real PostgreSQL with 25 simultaneous voters.
- **SOLID**: constructor injection across the production code.

Details, criteria and commands: [docs/DETALLE_TECNICO.md](./docs/DETALLE_TECNICO.md).

## Quick start

Requirement: Docker with Compose v2.

```bash
cp .env.example .env        # replace the demo secrets
docker compose up -d --build --wait
```

| Service | URL |
|---|---|
| API | http://localhost:8080 |
| Citizen portal | http://localhost:5174 |
| Admin portal | http://localhost:5173 |
| Auditor portal | http://localhost:5175 |

## Limitations

- Anonymity is not cryptographic: insertion order allows correlation. A legacy table still links citizen and option (retirement proposed, pending).
- CI workflows are defined **but have not yet run on GitHub**.
- The mobile app has not been tested on a physical device.
- No full WCAG review and no external security assessment.

## Authorship and license

**Academic group project.** Original development by the team: [LISTA DE INTEGRANTES ORIGINALES: pendiente de confirmar].

**Professionalization (portfolio).** Since then, the project has been professionalized by Candelaria Cinelli with AI assistance: QA stages, backend hardening, web and mobile clients, Docker Compose, CI definitions, real-stack E2E tests and documentation.

**License.** No open-source license is granted for the project as a whole. Third-party licenses are preserved, for example [AppMovil/LICENSE](./AppMovil/LICENSE) (MIT, Expo template).

The project is published with the permission of the original academic team.
## Structure

`Backend/` · `Frontend/` (admin, citizen, auditor) · `AppMovil/` · `e2e/` and `e2e-real/` · `docs/` · `.github/workflows/`
