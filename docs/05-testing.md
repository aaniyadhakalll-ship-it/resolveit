# ResolveIT: Testing

## Run the tests

```bash
cd backend
mvn verify          # compiles, runs unit tests and integration tests
```

- **Unit tests** run anywhere in a few seconds. No database, no Docker.
- **Integration tests** start a real PostgreSQL in Docker (Testcontainers). If Docker Desktop
  isn't running, they are **skipped**, not failed, and Maven prints them as skipped.
- GitHub Actions runs everything on every push (Docker is available there), see `.github/workflows/ci.yml`.

Frontend checks:

```bash
cd frontend
npm run build       # TypeScript type-check + production build
```

## What is tested, and why

### 1. Priority classification: `PriorityClassifierTest` (unit)

The engine is plain Java (facts in, priority out), so each rule is tested directly.

- Every example from the original brief, checking both the **priority** and **which rule fired**:
  complete outage → Critical, security → Critical/High, several people locked out → High,
  one person locked out → Medium, routine install → Low.
- Security is never below High, for **every** combination of severity and scope (a parameterised test).
- Routine keywords only lower *minor software* tickets. "Install keeps failing, can't work"
  stays Medium.
- Configuration really controls behaviour: reordering rules changes the result, leaving a rule
  out switches it off, and an unknown rule id fails at startup.

### 2. Ticket lifecycle: `StatusTransitionPolicyTest` (unit)

- Who may make each move (staff vs the reporter vs another employee).
- Which moves need a reason or a resolution note.
- **Every** status pair not in the lifecycle table is rejected. The test generates all 25
  combinations and checks the 18 illegal ones, so a new illegal path can't sneak in.

### 3. Business rules: `IncidentServiceTest` (unit, Mockito)

Repositories are replaced with Mockito mocks, so the service's rules are tested in isolation:

- Creating a ticket runs the classifier and writes a `CREATED` audit entry.
- Employees get 404 for someone else's ticket; staff can see any ticket.
- Staff-only fields (classification rule) are hidden from employees.
- Resolving without a note is rejected **and nothing is recorded**.
- Starting work auto-assigns the agent; reopening clears the resolved time.
- Employees can't change priority; a manual priority change is logged as internal and keeps
  the engine's original suggestion.
- Tickets can only be assigned to active agents/admins.

### 4. Whole API: `AuthIntegrationTest` and `IncidentWorkflowIntegrationTest` (integration)

These send real HTTP requests through Spring Security, the controllers, services, Flyway
migrations and PostgreSQL:

- Register → log in → `/users/me`; the password hash is never in a response.
- Registration can't choose a role; duplicate email → 409; weak password → 400 with field details.
- No token or a fake token → 401; employees → 403 on admin/report endpoints.
- A deactivated user is locked out **immediately**, even with a still-valid token.
- **Full lifecycle:** submit → classified High → agent starts (auto-assigned) → public comment +
  internal note → employee sees only the public comment → resolve without note (400) → resolve →
  employee confirms → audit trail contains exactly the expected six events in order.
- Employees can't see each other's tickets (detail, comments, or in search results).
- Employees can't write internal notes or change priority.
- Illegal transitions → 409.
- Priority overrides appear in the agent's history but not the employee's.
- Admin reports return data; an invalid trend interval → 400.

## Reading a test

Tests follow **Arrange, Act, Assert**:

```java
@Test
void resolvingWithoutANoteIsRejectedAndNothingIsRecorded() {
    Incident incident = existingTicketOf(employee);          // Arrange: a ticket exists...
    incident.moveTo(IncidentStatus.IN_PROGRESS, NOW);        // ...and is in progress

    assertThatThrownBy(() -> service.changeStatus(10L,       // Act: agent tries to resolve
            new ChangeStatusRequest(RESOLVED, null, "   "), agent))
            .isInstanceOf(BadRequestException.class);        // Assert: rejected...
    assertThat(incident.getStatus()).isEqualTo(IN_PROGRESS); // ...status unchanged...
    verifyNoInteractions(auditService);                      // ...and no history written
}
```

## Manual test checklist (before a demo)

1. `docker compose up -d`, start backend with `DEMO_DATA_ENABLED=true`, start frontend.
2. Log in as `priya@demo.resolveit.dev`: see only Priya's tickets; submit a new one; try a
   URL like `/tickets/1` for a ticket that isn't hers → "Ticket not found".
3. Log in as `jordan@demo.resolveit.dev`: queue sorted by urgency; open a ticket; start work,
   add an internal note, resolve.
4. Back as Priya: the internal note is not visible; confirm or reopen.
5. Log in as `admin@demo.resolveit.dev`: dashboard numbers and charts; promote a user to agent;
   deactivate one and confirm they're logged out on their next action.
6. Resize the browser to phone width: every page still works.
