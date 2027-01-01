# ResolveIT: Database design

The database has five tables. The structure is created by Flyway migration files in
`backend/src/main/resources/db/migration/`, never by hand and never by Hibernate guessing.

## ER diagram

GitHub draws this diagram automatically. Read `||--o{` as "one ... to many ...".

```mermaid
erDiagram
    USERS ||--o{ INCIDENTS : "reports (reporter_id)"
    USERS |o--o{ INCIDENTS : "is assigned (assignee_id)"
    INCIDENT_CATEGORIES ||--o{ INCIDENTS : "classifies"
    INCIDENTS ||--o{ INCIDENT_COMMENTS : "has"
    USERS ||--o{ INCIDENT_COMMENTS : "writes"
    INCIDENTS ||--o{ INCIDENT_HISTORY : "has audit trail"
    USERS ||--o{ INCIDENT_HISTORY : "performed"

    USERS {
        bigint id PK
        varchar email UK "always lower-case"
        varchar full_name
        varchar password_hash "BCrypt, never the password"
        varchar role "EMPLOYEE | AGENT | ADMIN"
        boolean active
        timestamptz created_at
    }
    INCIDENT_CATEGORIES {
        bigint id PK
        varchar name UK
        varchar description
        varchar kind "what the priority rules look at"
        boolean active "deactivated, never deleted"
        timestamptz created_at
    }
    INCIDENTS {
        bigint id PK
        varchar title
        text description
        bigint category_id FK
        varchar severity "MINOR | MAJOR | BLOCKING"
        varchar impact_scope "JUST_ME ... WHOLE_COMPANY"
        varchar status "OPEN ... CLOSED"
        varchar priority "CRITICAL ... LOW"
        smallint priority_rank "1-4, for sorting"
        varchar priority_source "ENGINE | MANUAL"
        varchar engine_priority "original suggestion"
        varchar classification_rule "rule that fired"
        bigint reporter_id FK
        bigint assignee_id FK "nullable"
        text resolution_note
        timestamptz created_at
        timestamptz updated_at
        timestamptz resolved_at
        timestamptz closed_at
        bigint version "optimistic locking"
    }
    INCIDENT_COMMENTS {
        bigint id PK
        bigint incident_id FK
        bigint author_id FK
        text body
        boolean internal "true = staff only"
        timestamptz created_at
    }
    INCIDENT_HISTORY {
        bigint id PK
        bigint incident_id FK
        bigint actor_id FK
        varchar event_type
        varchar field_name
        varchar old_value
        varchar new_value
        text reason
        boolean internal
        timestamptz created_at
    }
```

## Design decisions, explained

**Why is `role` a column and not a separate `roles` table?**
The brief lists "Role" as an entity. But there are exactly three roles, the code treats each
one differently, and a user has exactly one. A lookup table would add a join to every request
with no benefit. So it's a Java `enum` stored as text, with a `CHECK` constraint so the database
itself rejects anything else. If roles ever became configurable (custom roles with custom
permissions), a table would be the right move. See [ADR 0006](adr/0006-roles-as-enum.md).

**Why no separate `incident_assignments` table?**
The *current* assignee is one column on `incidents` (`assignee_id`). The *history* of
assignments ("Jordan → Amara at 10:42") is already in `incident_history` with event type
`ASSIGNMENT_CHANGED`. A third table would store the same facts twice, and two copies of a fact
can drift apart. This follows the brief's "avoid unnecessarily complicated relationships".

**Why store enums as text, not numbers?**
`'IN_PROGRESS'` is readable in any SQL tool, and adding a new value in the middle of the Java
enum can't silently change the meaning of old rows (which happens with numeric ordinals).

**Why `priority_rank`?**
Sorting the text alphabetically gives CRITICAL, HIGH, LOW, MEDIUM, which is wrong. The rank
(1–4) sorts correctly and can be indexed. The Java entity keeps it in sync automatically.

**Why both `priority` and `engine_priority`?**
`priority` is the current value. `engine_priority` + `classification_rule` record what the
engine originally suggested and why. That lets reports show how often agents override the
engine, which is a useful signal for tuning the rules.

**Why `version`?**
Optimistic locking. If two agents save the same ticket at the same moment, the second save
fails with 409 Conflict ("someone else updated this ticket") instead of silently wiping out
the first agent's change.

**Why `TIMESTAMPTZ`?**
It stores an exact moment in time (UTC). The browser converts it to each user's local time, so
a Toronto agent and a Vancouver employee both see correct local times.

## Constraints (the database's own safety net)

| Constraint | What it prevents |
|---|---|
| `uq_users_email` + `ck_users_email_lowercase` | Two accounts for the same email, including `Priya@x.com` vs `priya@x.com` |
| `ck_users_role`, `ck_incidents_status`, `ck_incidents_priority`... | Any value outside the allowed list, even from a buggy script |
| `ck_incidents_resolved_has_note` | A RESOLVED ticket without a resolution note |
| Foreign keys everywhere | Comments or history pointing at tickets or users that don't exist |
| `NOT NULL` on required columns | Half-filled rows |

The Java code checks all of these rules first and gives friendly error messages. The
constraints are a second line of defence.

## Indexes

An index is like a book's index: it lets the database jump to matching rows instead of reading
every row. Each index here matches a real query the app runs:

| Index | Used by |
|---|---|
| `incidents(reporter_id)` | "My tickets" for every employee |
| `incidents(assignee_id)` | Agent queue, "Assigned to me" |
| `incidents(status)`, `incidents(priority_rank)`, `incidents(category_id)` | Filters and "most urgent first" sort |
| `incidents(created_at)`, `incidents(resolved_at)` | Trend report date ranges |
| `incident_comments(incident_id, created_at)` | Loading one ticket's conversation in order |
| `incident_history(incident_id, id)` | Loading one ticket's audit trail in order |

Primary keys and unique constraints get an index automatically.

## Migrations

| File | What it does |
|---|---|
| `V1__init_schema.sql` | Creates all tables, constraints and indexes |
| `V2__seed_categories.sql` | Inserts the six default categories (reference data every install needs) |

Rule: **never edit a migration that has already run.** To change the schema, add `V3__...sql`.
Flyway records which files have run in its own table (`flyway_schema_history`).

Demo data is deliberately **not** a migration: it's created by `DemoDataSeeder` only when
`DEMO_DATA_ENABLED=true`, and all demo accounts use the `@demo.resolveit.dev` domain, so it
is clearly separated from real data.
