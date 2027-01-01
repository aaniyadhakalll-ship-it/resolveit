# ADR 0005: Append-only audit history

**Status:** Accepted (implemented in Stage 8) · **Stage:** 1

## Context
The brief requires an immutable record of who created, assigned, re-prioritised or changed the status of each ticket, and when, enforced through application-level controls.

## Decision
- A dedicated `incident_history` table. Each row is one event: `incident_id, actor_id, event_type, field, old_value, new_value, reason, created_at`.
- **Only one code path writes to it:** `AuditService.record(...)`, called by `IncidentService` **inside the same transaction** as the change. Either both are saved or neither is.
- `IncidentHistoryRepository` exposes **only** save-and-read methods. No update or delete method exists anywhere in the code.
- The JPA entity is marked immutable (`@Immutable`), with no setters, so Hibernate never issues `UPDATE` for it.
- Each event has a `visibility` (PUBLIC or INTERNAL) so employees see "status changed to Resolved" but not internal-only events.

## Why not just keep an "updated_at" column on incidents?
That only shows the *latest* change, not who did what over time. Audit questions like "who downgraded this from Critical?" need full history.

## Possible hardening (stretch goal)
A PostgreSQL trigger that rejects `UPDATE` and `DELETE` on `incident_history`, so even direct database access can't alter it. That goes beyond the brief's "application-level" requirement and is a good extra to mention in interviews.
