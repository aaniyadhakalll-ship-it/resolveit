# ResolveIT

**An IT incident management system for internal IT departments.** Employees report technical problems, support agents triage and resolve them, and administrators monitor how the IT team is performing.

Java 21 · Spring Boot · Spring Security (JWT) · PostgreSQL · Flyway · React · TypeScript · Tailwind CSS · JUnit 5 · Mockito · Testcontainers

> **Live demo:** _add your deployed URL here_ · **API docs:** `/swagger-ui.html` on the backend
>
> _After your first push, add the CI badge:_ `![CI](https://github.com/YOUR-USERNAME/resolveit/actions/workflows/ci.yml/badge.svg)`

<!-- Screenshots: save them in docs/screenshots/ (see docs/08-portfolio-and-interviews.md) and add e.g.
![Agent queue](docs/screenshots/agent-queue.png)
-->

---

## What it does

| Role | What they can do |
|---|---|
| **Employee** | Submit tickets, track progress, reply to the support team, confirm a fix or reopen a ticket |
| **IT Support Agent** | Work a queue sorted by urgency, assign tickets, move them through the lifecycle, override priority, write internal notes and resolution notes |
| **Administrator** | Everything an agent can do, plus user and category management and the reporting dashboard |

Main features:

- **Automatic priority classification.** A configurable rule engine sets Critical/High/Medium/Low from the category, the severity the employee reports, and how many people are affected. Every ticket records *which rule* decided, and agents can override with a reason.
- **Enforced lifecycle.** `Open → In Progress → Pending → Resolved → Closed`, with who-may-do-what rules checked on the server. Illegal moves are rejected with 409.
- **Immutable audit trail.** Creation, status, priority and assignment changes are recorded with who and when, in the same transaction as the change. There is no code path that edits or deletes history.
- **Private internal notes.** Filtered out at the database query for employees, so they can't leak through the UI.
- **Admin reporting.** Open/critical/resolved counts, average resolution time, breakdowns by priority and category, created-vs-resolved trends.
- **Responsive UI.** Works on desktop, tablet and phone, with accessible labels, keyboard focus, and status shown by text as well as colour.

## Architecture

```mermaid
flowchart LR
  UI["React + TypeScript<br/>(browser)"] -- "HTTPS + JSON<br/>Bearer token" --> SEC["Spring Security<br/>JWT + roles"]
  SEC --> C["Controllers"] --> S["Services<br/>business rules"]
  S --> CL["Priority<br/>classifier"]
  S --> TP["Lifecycle<br/>policy"]
  S --> AU["Audit<br/>service"]
  S --> R["Repositories<br/>(Spring Data JPA)"]
  R --> DB[("PostgreSQL<br/>Flyway migrations")]
```

Details: [architecture](docs/02-architecture.md) · [database & ER diagram](docs/03-database.md) · [design decisions (ADRs)](docs/adr/)

## Run it locally

**You need:** Java 21, Maven 3.9+, Node.js 22+, Docker Desktop.
**On Windows with VS Code?** Follow the step-by-step [Windows + VS Code guide](docs/windows-vscode-setup.md).

```bash
# 1. Settings: copy the example file and fill in your own values
cp .env.example .env          # Windows PowerShell: Copy-Item .env.example .env
#    then edit .env: at least DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD, DEMO_PASSWORD

# 2. Database
docker compose up -d

# 3. Backend  ->  http://localhost:8080  (Swagger UI: /swagger-ui.html)
cd backend
mvn spring-boot:run

# 4. Frontend (in a second terminal)  ->  http://localhost:5173
cd frontend
npm install
npm run dev
```

With `DEMO_DATA_ENABLED=true`, an empty database is filled with 18 realistic tickets and these accounts (password = your `DEMO_PASSWORD`):

| Role | Email |
|---|---|
| Employee | `priya@demo.resolveit.dev` (also `marcus@`, `sofia@`) |
| Agent | `jordan@demo.resolveit.dev` (also `amara@`) |
| Admin | `admin@demo.resolveit.dev` |

No secrets are stored in the code: every password and key comes from environment variables.

## Tests

```bash
cd backend && mvn verify       # unit tests + integration tests (integration tests need Docker running)
cd frontend && npm run build   # TypeScript type-check + production build
```

What's covered and why: [docs/05-testing.md](docs/05-testing.md). GitHub Actions runs both on every push.

## Project structure

```
resolveit/
├── backend/               Spring Boot API (Java 21, Maven)
│   └── src/main/java/com/resolveit/
│       ├── auth/ user/ category/ incident/ comment/
│       ├── classification/   rule engine (one class per rule)
│       ├── audit/            append-only history
│       ├── reporting/        dashboard SQL
│       └── config/ common/ bootstrap/
├── frontend/              React + TypeScript + Tailwind (Vite)
│   └── src/ api/ auth/ components/ pages/ lib/ types/
├── docs/                  requirements, architecture, database, API, testing, deployment, guides
├── docker-compose.yml     local PostgreSQL
└── .github/workflows/     CI
```

## Documentation

| | |
|---|---|
| [Requirements](docs/01-requirements.md) | Numbered rules, permission matrix, lifecycle, priority rules |
| [Architecture](docs/02-architecture.md) | Layers, one request end to end, folder layout |
| [Database](docs/03-database.md) | ER diagram, constraints, indexes, migrations |
| [API reference](docs/04-api.md) | Every endpoint, examples, status codes |
| [Testing](docs/05-testing.md) | What's tested and why, manual demo checklist |
| [Deployment](docs/06-deployment.md) | Neon/Render + Render + Vercel, step by step |
| [How the code works](docs/07-how-the-code-works.md) | Guided tour of the Java and Spring concepts |
| [Portfolio kit](docs/08-portfolio-and-interviews.md) | Resume bullets and interview talking points |
| [Glossary](docs/glossary.md) | Plain-language definitions |

## Roadmap

- [x] Requirements and architecture
- [x] Database design (Flyway migrations, constraints, indexes)
- [x] Authentication and role-based access (JWT, BCrypt)
- [x] Incident management and lifecycle
- [x] Priority classification engine
- [x] Audit history
- [x] Reporting APIs and admin dashboard
- [x] React frontend, connected end to end
- [x] Automated tests and CI
- [x] Deployment configuration (Dockerfile, Vercel/Netlify config, guide)
- [ ] Deploy and add the live link
- [ ] Future: email/Slack notifications, SLA timers, attachments, SSO

## License

[MIT](LICENSE)
