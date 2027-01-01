# Portfolio kit: resume, interview talking points, screenshots

## Resume entry

**ResolveIT: IT Incident Management System** · Java 21, Spring Boot, PostgreSQL, React, TypeScript
*GitHub: github.com/YOUR-USERNAME/resolveit · Live demo: YOUR-URL*

Pick 3–4 bullets:

- Built a full-stack IT service management platform (Spring Boot REST API + React/TypeScript) with
  JWT authentication and role-based access control for employees, support agents and administrators.
- Designed a configurable, rule-based priority classification engine using the Strategy pattern;
  rules are independently unit-tested and their order is controlled by configuration, not code.
- Enforced a ticket lifecycle state machine and an append-only audit trail recorded in the same
  database transaction as each change, with internal notes filtered out on the server.
- Modelled a normalized PostgreSQL schema with Flyway migrations, CHECK/foreign-key constraints,
  query-driven indexes and optimistic locking to prevent lost updates.
- Wrote JUnit 5 / Mockito unit tests and Testcontainers integration tests against a real
  PostgreSQL, run automatically in a GitHub Actions CI pipeline.
- Built role-aware admin reporting (resolution time, priority/category breakdowns, trends)
  with hand-written aggregate SQL and Recharts visualizations.

Adjust numbers only to things you can back up (e.g. test counts after you run `mvn verify`).

## Interview talking points

Practise saying each in about 60 seconds. Each follows: **situation → decision → why → trade-off.**

**1. "Walk me through the architecture."**
React single-page app → REST/JSON with a bearer token → Spring Boot in three layers
(controllers, services, repositories) → PostgreSQL. I chose a modular monolith over microservices
because creating a ticket and writing its audit entry must happen in one transaction, and
splitting services would have turned that into a distributed-transaction problem with no
benefit at this scale. The packages are split by feature, so a module could be extracted later.

**2. "Tell me about the priority engine."**
Each rule is a small class implementing a `PriorityRule` interface; the classifier asks them in
order and the first match wins. Rule order and keywords come from configuration, and an unknown
rule id stops the app at startup so typos can't silently disable a rule. The result stores
*which* rule fired, so agents can see why a ticket is High, and reports can track how often
humans override it. Trade-off: rules are simple and explainable, but they can't learn. That's a
deliberate first step before any ML, and the interface would let an ML classifier slot in as another rule.

**3. "How do you enforce permissions?"**
Three layers. URL rules in Spring Security (`/api/admin/**` needs ADMIN). Service checks
against the user's *current* role loaded from the database, so deactivation is instant even
with an unexpired token. And queries that simply don't return forbidden data: an employee's
comment query excludes internal notes at the SQL level. The UI hides buttons using
`allowedTransitions` and `permissions` computed by the server, but the UI is never trusted.

**4. "Why return 404 instead of 403 for someone else's ticket?"**
A 403 confirms the ticket exists, which leaks information (ticket ids, activity levels).
404 gives nothing away. It's the same reasoning behind the login error saying "invalid email
or password" rather than which one was wrong, and behind the dummy password check that makes
unknown-email logins take the same time.

**5. "How is the audit log immutable?"**
Only `AuditService` writes history, and its method requires an existing transaction
(`Propagation.MANDATORY`), so an audit entry is always saved with the change it describes, or
not at all. The entity is `@Immutable` with no setters, and its repository exposes only save and
find, with no delete. A PostgreSQL trigger rejecting UPDATE/DELETE would be the next hardening
step for protection against direct database access.

**6. "A challenge you hit?"**
Good candidates, if they come up while you run and extend it:
- Lazy-loading errors after turning off open-session-in-view, fixed by mapping to DTOs inside the
  transaction and using `@EntityGraph` (and explaining the N+1 problem).
- Sorting by priority alphabetically gave CRITICAL, HIGH, LOW, MEDIUM; fixed with a stored rank column.
- Two agents editing the same ticket; solved with optimistic locking (`@Version`) → 409.
Use a challenge you actually experienced; interviewers ask follow-up questions.

**7. "What would you add next?"**
Email/Slack notifications, SLA timers per priority (e.g. Critical answered within 1 hour),
file attachments, refresh tokens, and company SSO login.

## Screenshots to take (for the README)

Run locally with demo data, then capture at 1280px wide:

1. Login page
2. Employee: "Report an issue" form
3. Employee: ticket details (public conversation only)
4. Agent queue (sorted by urgency)
5. Agent: ticket details with an internal note (yellow) and the Actions panel
6. Admin dashboard (stat cards + charts)
7. Reports page (trend chart)
8. One phone-width screenshot (ticket details)

Save them in `docs/screenshots/` and reference them from the README.
