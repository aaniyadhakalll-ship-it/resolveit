# Backend (Spring Boot)

The REST API: Java 21, Spring Boot 3.5, Spring Security with JWT, Spring Data JPA, Flyway, PostgreSQL.

## Run

From the repository root, make sure `.env` exists and PostgreSQL is running (`docker compose up -d`). Then:

```bash
cd backend
mvn spring-boot:run
```

- API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

**In IntelliJ:** open the `backend` folder (or the repo root and add `backend/pom.xml` as a Maven
project), wait for dependencies to download, then run `ResolveItApplication`. Set the run
configuration's working directory to `backend` so it finds `../.env`.

The app reads settings from environment variables, or from a `.env` file in the repo root or
`backend/` (see `.env.example`). It refuses to start without a `JWT_SECRET` of at least 32 characters.

## Test

```bash
mvn verify
```

Integration tests need Docker running (they start a throwaway PostgreSQL). Without Docker
they're skipped and the unit tests still run.

## Layout

See [docs/02-architecture.md § 4](../docs/02-architecture.md#4-backend-package-structure) and the
beginner tour in [docs/07-how-the-code-works.md](../docs/07-how-the-code-works.md).

## Build a container image

```bash
docker build -t resolveit-backend .
```
