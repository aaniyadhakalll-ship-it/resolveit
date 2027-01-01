# ResolveIT: Architecture

This document explains **how** ResolveIT is built and **why**. For what it must do, see [01-requirements.md](01-requirements.md). Unfamiliar words are defined in the [glossary](glossary.md).

---

## 1. The big picture

ResolveIT has three separate parts that talk to each other:

```mermaid
flowchart LR
  subgraph Browser["User's browser"]
    UI["React + TypeScript app<br/>(what the user sees)"]
  end

  subgraph Server["Spring Boot backend (Java)"]
    SEC["Security filter<br/>checks token and role"]
    C["Controllers<br/>receive HTTP requests"]
    S["Services<br/>business rules"]
    CL["Priority classifier"]
    TP["Status transition policy"]
    AU["Audit service"]
    R["Repositories<br/>talk to the database"]
  end

  DB[("PostgreSQL<br/>database")]

  UI -- "HTTPS request + JSON<br/>Authorization: Bearer token" --> SEC
  SEC --> C --> S
  S --> CL
  S --> TP
  S --> AU
  S --> R
  AU --> R
  R -- SQL --> DB
```

1. **Frontend (React).** Runs in the user's browser. It draws screens and sends requests, but it is **not trusted**: anyone can open browser dev tools and send any request they like. That's why every permission check also happens on the server.
2. **Backend (Spring Boot).** Runs on a server. It's the "brain": it checks who you are, decides whether you're allowed to do something, applies the business rules, and reads or writes the database.
3. **Database (PostgreSQL).** Stores everything permanently in tables. Only the backend talks to it. The browser never connects to the database directly.

They talk using a **REST API**: the frontend sends a request like `POST /api/incidents` with JSON data, and the backend answers with a status code (like `201 Created`) and JSON.

This design is a **modular monolith**: one backend application, internally split into clearly separated modules. See [ADR 0001](adr/0001-layered-modular-monolith.md) for why it isn't microservices.

---

## 2. Layers inside the backend

The backend is organised in **layers**. Each layer has one job and only talks to the layer directly below it.

A restaurant is a good way to picture it:

| Layer | Restaurant equivalent | Job in ResolveIT | Must NOT |
|---|---|---|---|
| **Controller** | Waiter | Receives the HTTP request, checks the input is well-formed, calls a service, and turns the result into an HTTP response | Contain business rules or touch the database |
| **Service** | Chef | Business logic: "only agents can assign", "resolving needs a note", "log this change" | Know about HTTP (status codes, request objects) |
| **Repository** | Pantry | Saves and loads data from the database | Make business decisions |
| **Entity** | Ingredient in the pantry | A Java class that matches a database table (`Incident` ↔ `incidents`) | Be sent directly to the browser |
| **DTO** | The plate the food goes out on | The exact shape of data going in or out of the API | Contain logic |

**Why separate entities and DTOs?** The `Incident` entity holds everything, including internal notes and other users' details. If we sent it straight to the browser, we'd risk leaking internal notes to employees (a hard rule in the brief). A DTO like `IncidentResponse` contains **only** the fields we choose to show, and there's a separate version for employees that has no internal fields at all.

---

## 3. Following one request end to end

**Scenario:** Priya (an employee) reports that her whole team can't log in to the VPN.

1. **React** sends a request:
   `POST /api/incidents` with header `Authorization: Bearer eyJhbGci…` and body
   `{ "title": "Team can't log in to VPN", "description": "…", "categoryId": 4, "severity": "BLOCKING", "impactScope": "MY_TEAM" }`
2. **Security filter** reads the token, checks its signature and expiry, and works out that the request comes from Priya with role `EMPLOYEE`. An invalid or missing token gets **401 Unauthorized** and stops here.
3. **`IncidentController.create(...)`**: Spring turns the JSON into a `CreateIncidentRequest` DTO and runs validation (title length and so on). Bad input gets **400 Bad Request** with a list of which fields are wrong.
4. **`IncidentService.create(...)`**:
   - asks **`PriorityClassifier`** for a priority. The rule `ACCESS_MULTI` matches, so the result is **HIGH**.
   - builds a new `Incident` entity with status `OPEN`, priority `HIGH`, rule `ACCESS_MULTI`, and reporter Priya
   - saves it through **`IncidentRepository`**
   - asks **`AuditService`** to record "created by Priya, priority HIGH via ACCESS_MULTI"
   - all of this happens inside one **transaction**, so if any step fails, nothing is saved
5. **Controller** converts the saved entity into an `IncidentResponse` DTO and returns **201 Created**.
6. **React** shows "Ticket #142 created, priority: High".

---

## 4. Backend package structure

We group code **by feature first, then by layer**. Everything about incidents lives together, so it's easy to find.

```
backend/
├── pom.xml                              Maven build file: dependencies and Java version
├── Dockerfile                           Container image for deployment
└── src/
    ├── main/
    │   ├── java/com/resolveit/
    │   │   ├── ResolveItApplication.java       Starting point (main method)
    │   │   ├── config/                         SecurityConfig, OpenApiConfig, CORS, Clock
    │   │   ├── common/
    │   │   │   ├── exception/                  GlobalExceptionHandler + one exception per HTTP error
    │   │   │   └── dto/                        ApiError, PageResponse
    │   │   ├── auth/                           Register, login, JWT creation (JwtService)
    │   │   ├── user/                           User, Role, CurrentUserService, admin user management
    │   │   ├── category/                       IncidentCategory + admin category management
    │   │   ├── incident/                       Incident, IncidentService, StatusTransitionPolicy, search filters
    │   │   │   └── dto/
    │   │   ├── comment/                        Public comments and internal notes
    │   │   ├── classification/                 PriorityClassifier, PriorityRule interface
    │   │   │   └── rules/                      One class per rule
    │   │   ├── audit/                          IncidentHistory (append-only) + AuditService
    │   │   ├── reporting/                      Dashboard statistics (hand-written SQL)
    │   │   └── bootstrap/                      First admin account + optional demo data
    │   └── resources/
    │       ├── application.yml                 Settings (values come from environment variables)
    │       └── db/migration/                   Flyway SQL: V1__init_schema.sql, V2__seed_categories.sql
    └── test/java/com/resolveit/                Unit tests + integration tests (see docs/05-testing.md)
```

Assignment has no package of its own: assigning is a change to an incident, so it lives in
`IncidentService`, and its history lives in the audit trail (see [03-database.md](03-database.md)).

Inside a feature package, class names tell you the layer: `IncidentController`, `IncidentService`, `IncidentRepository`, `Incident` (entity), `dto/IncidentResponse`.

## 5. Frontend structure

```
frontend/src/
├── api/            client.ts (the one place that does HTTP) + endpoints.ts (one function per endpoint)
├── auth/           AuthContext (who is logged in), RequireAuth (route guard by role)
├── components/     Reusable UI: Button, Card, Badges, Form fields, TicketTable, charts, AppLayout…
├── lib/            format.ts (labels, dates), useAsync.ts (load data + loading/error state)
├── pages/          One file per screen (Login, SubmitTicket, MyTickets, AgentDashboard, TicketDetails,
│                   AdminDashboard, Reports, AdminUsers, AdminCategories)
├── types/          api.ts: TypeScript types matching the backend DTOs
└── App.tsx         Routes: which page is at which URL, and who may open it
```

The UI **changes by role**, for example by hiding the "Internal note" tab from employees. That's a convenience, not security. The backend would refuse anyway.

---

## 6. API draft

The full, always-current reference is Swagger UI at `/swagger-ui.html`; see also [04-api.md](04-api.md). All paths start with `/api`.

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/auth/register` | Public | Create employee account |
| POST | `/auth/login` | Public | Get a token |
| GET | `/users/me` | Logged in | Current user's profile and role |
| GET | `/users/assignable` | Agent, Admin | Active agents/admins for the assign dropdown |
| POST | `/incidents` | Logged in | Submit a ticket |
| GET | `/incidents` | Logged in | List tickets (employees get only their own). Filters: `status`, `activeOnly`, `priority`, `categoryId`, `assigneeId`, `unassigned`, `queue`, `reportedByMe`, `q`, `page`, `size`, `sort` |
| GET | `/incidents/{id}` | Owner, Agent, Admin | Ticket details |
| PATCH | `/incidents/{id}/status` | See lifecycle rules | Change status |
| PATCH | `/incidents/{id}/priority` | Agent, Admin | Change priority (reason if overriding) |
| PUT | `/incidents/{id}/assignee` | Agent, Admin | Assign or unassign |
| GET | `/incidents/{id}/comments` | Owner, Agent, Admin | Comments (employees get public only) |
| POST | `/incidents/{id}/comments` | Owner, Agent, Admin | Add a comment (`internal: true` only for staff) |
| GET | `/incidents/{id}/history` | Owner, Agent, Admin | Activity log |
| GET | `/categories` | Logged in | Active categories for the form |
| POST/PATCH | `/admin/categories…` | Admin | Manage categories |
| GET | `/admin/users` | Admin | List users |
| PATCH | `/admin/users/{id}` | Admin | Change role or deactivate |
| GET | `/reports/summary` | Admin | Totals and average resolution time |
| GET | `/reports/by-priority`, `/reports/by-category` | Admin | Breakdown charts |
| GET | `/reports/trends?from=&to=&interval=` | Admin | Created vs. resolved over time |

### HTTP status codes we use

| Code | Meaning | Example |
|---|---|---|
| 200 OK | Success, here's the data | Getting a ticket |
| 201 Created | New thing was made | Submitting a ticket |
| 204 No Content | Success, nothing to send back | Deactivating a category |
| 400 Bad Request | Your input is invalid | Title too short |
| 401 Unauthorized | You're not logged in (or the token expired) | Missing token |
| 403 Forbidden | You're logged in but not allowed | Employee opening reports |
| 404 Not Found | Doesn't exist, or you may not know it exists | Employee opening someone else's ticket |
| 409 Conflict | Request clashes with current state | `OPEN → RESOLVED` (not an allowed transition) |

---

## 7. Key design decisions

Each big decision has a short Architecture Decision Record (ADR) explaining the options considered and why we chose one. These make great interview material.

- [0001: Modular monolith with layered architecture](adr/0001-layered-modular-monolith.md)
- [0002: Stateless JWT authentication](adr/0002-jwt-authentication.md)
- [0003: Flyway for database migrations](adr/0003-flyway-migrations.md)
- [0004: Priority classification as a separate rule engine](adr/0004-rule-based-classification-engine.md)
- [0005: Append-only audit history](adr/0005-append-only-audit-history.md)
- [0006: Roles as an enum column, not a table](adr/0006-roles-as-enum.md)

## 8. Environments and configuration

| Environment | Where | Database | Secrets come from |
|---|---|---|---|
| `local` | Your laptop | PostgreSQL in Docker | A `.env` file (git-ignored) |
| `test` | Automated tests | Throwaway PostgreSQL (Testcontainers) | Test config |
| `prod` | Cloud host (chosen in Stage 13) | Managed PostgreSQL | The host's environment-variable settings |

The code reads values like `${DB_PASSWORD}` and `${JWT_SECRET}` from the environment, so the same code runs everywhere without passwords ever being written into it. A committed `.env.example` file lists the variable **names** with fake values so others know what to set.
